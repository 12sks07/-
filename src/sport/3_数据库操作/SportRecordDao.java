package sport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 打卡记录表的数据库操作（本项目方法最多的一个类）。
 * 增、删、改、按月份查、查最近几条、算今日/近 7 天/本月汇总。
 */
public class SportRecordDao {

    /** 新增一条打卡，返回受影响行数 */
    public int insert(SportRecord record) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) "
                       + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, record.getUserId());
            ps.setInt(2, record.getTypeId());
            setIntOrNull(ps, 3, record.getPlanId());
            ps.setDouble(4, record.getDurationMin());
            setDoubleOrNull(ps, 5, record.getAmount());
            ps.setDouble(6, record.getCalorie());
            ps.setTimestamp(7, new Timestamp(record.getRecordTime().getTime()));//年月日时分秒
            ps.setString(8, record.getRemark());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("保存打卡失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 修改一条打卡（时长、数量、热量、时间、备注、所属计划） */
    public int update(SportRecord record) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE sport_record SET type_id = ?, plan_id = ?, duration_min = ?, "
                       + "amount = ?, calorie = ?, record_time = ?, remark = ? WHERE record_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, record.getTypeId());
            setIntOrNull(ps, 2, record.getPlanId());
            ps.setDouble(3, record.getDurationMin());
            setDoubleOrNull(ps, 4, record.getAmount());
            ps.setDouble(5, record.getCalorie());
            ps.setTimestamp(6, new Timestamp(record.getRecordTime().getTime()));
            ps.setString(7, record.getRemark());
            ps.setInt(8, record.getRecordId());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改打卡失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 删除一条打卡 */
    public int delete(int recordId) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "DELETE FROM sport_record WHERE record_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, recordId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除打卡失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 查某个用户某个月的全部打卡（表格显示用，带运动名称和单位） */
    public List<SportRecord> findByMonth(int userId, int year, int month) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SportRecord> list = new ArrayList<SportRecord>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT r.*, st.type_name, st.unit, p.plan_name "
                       + "FROM sport_record r "
                       + "INNER JOIN sport_type st ON st.type_id = r.type_id "
                       + "LEFT JOIN sport_plan p ON p.plan_id = r.plan_id "
                       + "WHERE r.user_id = ? AND YEAR(r.record_time) = ? AND MONTH(r.record_time) = ? "
                       + "ORDER BY r.record_time DESC";//降序
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            ps.setInt(2, year);
            ps.setInt(3, month);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toRecord(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("查询打卡记录失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 查最近 8 条打卡（首页显示用） */
    public List<SportRecord> findRecent(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SportRecord> list = new ArrayList<SportRecord>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT TOP 8 r.*, st.type_name, st.unit, p.plan_name "
                       + "FROM sport_record r "
                       + "INNER JOIN sport_type st ON st.type_id = r.type_id "
                       + "LEFT JOIN sport_plan p ON p.plan_id = r.plan_id "
                       + "WHERE r.user_id = ? "
                       + "ORDER BY r.record_time DESC";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toRecord(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("查询最近打卡失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 今天的汇总：返回 {次数, 总分钟, 总热量} */
    public double[] sumToday(int userId) {
        String sql = "SELECT COUNT(*) AS times, "
                   + "ISNULL(SUM(duration_min), 0) AS minutes, "//将可能的null转化为
                   + "ISNULL(SUM(calorie), 0) AS kcal "
                   + "FROM sport_record "
                   + "WHERE user_id = ? AND CONVERT(DATE, record_time) = CONVERT(DATE, GETDATE())";//CONVERT,砍掉时分秒，变成纯日期 
        return sumBySql(sql, userId);
    }

    /** 近 7 天的汇总（含今天）：返回 {次数, 总分钟, 总热量} */
    public double[] sumLast7Days(int userId) {
        String sql = "SELECT COUNT(*) AS times, "
                   + "ISNULL(SUM(duration_min), 0) AS minutes, "
                   + "ISNULL(SUM(calorie), 0) AS kcal "
                   + "FROM sport_record "
                   + "WHERE user_id = ? AND record_time >= DATEADD(day, -6, CONVERT(date, GETDATE()))";//DATEADD 是 SQL Server 的日期加减函数
        return sumBySql(sql, userId);
    }

    /** 本月汇总，直接查视图 v_month_stat：返回 {次数, 总分钟, 总热量} */
    public double[] sumByMonth(int userId, int year, int month) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        double[] result = {0, 0, 0};
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT times, total_minutes, total_calorie FROM v_month_stat "
                       + "WHERE user_id = ? AND stat_year = ? AND stat_month = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            ps.setInt(2, year);
            ps.setInt(3, month);
            rs = ps.executeQuery();
            if (rs.next()) {
                result[0] = rs.getDouble("times");
                result[1] = rs.getDouble("total_minutes");
                result[2] = rs.getDouble("total_calorie");
            }
        } catch (Exception e) {
            throw new RuntimeException("查询月度汇总失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return result;
    }

    /** 查这个用户打过卡的所有日期（格式 2026-11-13），算连续打卡天数用 */
    public List<String> findRecordDates(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<String> list = new ArrayList<String>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT DISTINCT CONVERT(varchar(10), record_time, 23) AS d "//把带有时分秒的复杂时间，强行砍成一串长度为 10 的纯日期字符串
                       + "FROM sport_record WHERE user_id = ? ORDER BY d DESC";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(rs.getString("d"));
            }
        } catch (Exception e) {
            throw new RuntimeException("查询打卡日期失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 某个计划已经完成了几次打卡（删除计划前要先检查） */
    public int countByPlan(int planId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        int count = 0;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT COUNT(*) FROM sport_record WHERE plan_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, planId);
            rs = ps.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);//取第一列
            }
        } catch (Exception e) {
            throw new RuntimeException("统计计划打卡数失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return count;
    }

    /**
     * 某个计划某一天已经打了几次卡。
     * 用来挡住“同一个计划同一天重复打卡”，只比较日期，不看时分秒。
     */
    public int countByPlanAndDate(int planId, java.sql.Date day) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        int count = 0;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT COUNT(*) FROM sport_record "
                       + "WHERE plan_id = ? AND CONVERT(date, record_time) = CONVERT(date, ?)";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, planId);
            ps.setDate(2, day);
            rs = ps.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);
            }
        } catch (Exception e) {
            throw new RuntimeException("统计同一天打卡数失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return count;
    }

    /**
     * 删除这个用户的全部打卡（注销账号时用）。
     * 连接由 Service 的事务统一管理，所以这里只关自己的语句，不关连接。
     */
    public int deleteByUserId(int userId, Connection conn) throws Exception {
        String sql = "DELETE FROM sport_record WHERE user_id = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    /** 三段汇总 SQL 结构一样，抽出来共用一个方法 */
    private double[] sumBySql(String sql, int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        double[] result = {0, 0, 0};
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            if (rs.next()) {
                result[0] = rs.getDouble("times");
                result[1] = rs.getDouble("minutes");
                result[2] = rs.getDouble("kcal");
            }
        } catch (Exception e) {
            throw new RuntimeException("统计失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return result;
    }

    private SportRecord toRecord(ResultSet rs) throws Exception {
        SportRecord record = new SportRecord();
        record.setRecordId(rs.getInt("record_id"));
        record.setUserId(rs.getInt("user_id"));
        record.setTypeId(rs.getInt("type_id"));
        record.setPlanId(getIntOrNull(rs, "plan_id"));
        record.setDurationMin(rs.getDouble("duration_min"));
        record.setAmount(getDoubleOrNull(rs, "amount"));
        record.setCalorie(rs.getDouble("calorie"));
        record.setRecordTime(rs.getTimestamp("record_time"));
        record.setRemark(rs.getString("remark"));
        record.setTypeName(rs.getString("type_name"));
        record.setUnit(rs.getString("unit"));
        record.setPlanName(rs.getString("plan_name"));
        return record;
    }

    private Integer getIntOrNull(ResultSet rs, String column) throws Exception {
        int value = rs.getInt(column);
        if (rs.wasNull()) {
            return null;
        }
        return value;
    }

    private Double getDoubleOrNull(ResultSet rs, String column) throws Exception {
        double value = rs.getDouble(column);
        if (rs.wasNull()) {
            return null;
        }
        return value;
    }

    private void setIntOrNull(PreparedStatement ps, int index, Integer value) throws Exception {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private void setDoubleOrNull(PreparedStatement ps, int index, Double value) throws Exception {
        if (value == null) {
            ps.setNull(index, Types.DECIMAL);
        } else {
            ps.setDouble(index, value);
        }
    }
}
