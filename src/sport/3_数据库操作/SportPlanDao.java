package sport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 运动计划表的数据库操作。
 * 查询时连上了视图 v_plan_progress，所以能直接拿到“已完成次数”。
 */
public class SportPlanDao {

    /** 新增计划，状态由数据库默认给“进行中” */
    public int insert(SportPlan plan) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, "
                       + "start_date, end_date, remark) VALUES (?, ?, ?, ?, ?, ?, ?)";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, plan.getUserId());
            ps.setString(2, plan.getPlanName());
            setIntOrNull(ps, 3, plan.getTypeId());
            ps.setInt(4, plan.getTargetTimes());
            ps.setDate(5, new Date(plan.getStartDate().getTime()));//年月日
            ps.setDate(6, new Date(plan.getEndDate().getTime()));//年月日
            ps.setString(7, plan.getRemark());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("新建计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 修改计划内容 */
    public int update(SportPlan plan) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE sport_plan SET plan_name = ?, type_id = ?, target_times = ?, "
                       + "start_date = ?, end_date = ?, remark = ? WHERE plan_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, plan.getPlanName());
            setIntOrNull(ps, 2, plan.getTypeId());
            ps.setInt(3, plan.getTargetTimes());
            ps.setDate(4, new Date(plan.getStartDate().getTime()));
            ps.setDate(5, new Date(plan.getEndDate().getTime()));
            ps.setString(6, plan.getRemark());
            ps.setInt(7, plan.getPlanId());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 删除计划 */
    public int delete(int planId) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "DELETE FROM sport_plan WHERE plan_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, planId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 删除这个用户的全部计划（注销账号时用）。
     * 连接由 Service 的事务统一管理，所以这里只关自己的语句，不关连接。
     */
    public int deleteByUserId(int userId, Connection conn) throws Exception {
        String sql = "DELETE FROM sport_plan WHERE user_id = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    /** 改状态：已完成 / 已放弃 / 进行中 */
    public int updateStatus(int planId, String status) {//将计划planId对应的状态改成status
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE sport_plan SET status = ? WHERE plan_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, status);
            ps.setInt(2, planId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改计划状态失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 打完卡之后的自动结算：这个计划如果已经打够了目标次数，
     * 就把状态从“进行中”改成“已完成”。
     * 只动“进行中”的计划 —— 用户手动标过“已放弃”的，不能被这里翻回来。
     * 次数直接取视图 v_plan_progress 的 done_times，和界面显示的是同一个数。
     */
    public int autoFinishIfDone(int planId) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE sport_plan SET status = '已完成' "
                       + "WHERE plan_id = ? AND status = '进行中' "
                       + "AND EXISTS (SELECT 1 FROM v_plan_progress v "
                       + "             WHERE v.plan_id = sport_plan.plan_id "
                       + "               AND v.done_times >= sport_plan.target_times)";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, planId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("自动结算计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 打开计划页时的结算（惰性结算），也只动“进行中”的计划：
     *   1、已经打够次数   → 改成“已完成”（哪怕日期还没到）
     *   2、过了结束日期、次数却没打够 → 改成“已放弃”
     * 两条按顺序跑，第一条先把达标的挑走，第二条就只会处理没达标的。
     * 用 end_date < 今天 判断过期，今天当天还给它算“进行中”。
     */
    public int settleOneUser(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        int changed = 0;
        try {
            conn = DBUtil.getConnection();

            // 1、打够了次数 → 已完成
            String finishSql = "UPDATE sport_plan SET status = '已完成' "
                             + "WHERE user_id = ? AND status = '进行中' "
                             + "AND EXISTS (SELECT 1 FROM v_plan_progress v "
                             + "             WHERE v.plan_id = sport_plan.plan_id "
                             + "               AND v.done_times >= sport_plan.target_times)";
            ps = conn.prepareStatement(finishSql);
            ps.setInt(1, userId);
            changed = ps.executeUpdate();
            ps.close();

            // 2、过了结束日期还没打够 → 已放弃
            String giveUpSql = "UPDATE sport_plan SET status = '已放弃' "
                             + "WHERE user_id = ? AND status = '进行中' "
                             + "AND end_date < CAST(GETDATE() AS DATE) "		//CAST(... AS DATE)强制类型转换
                             + "AND EXISTS (SELECT 1 FROM v_plan_progress v "
                             + "             WHERE v.plan_id = sport_plan.plan_id "
                             + "               AND v.done_times < sport_plan.target_times)";
            ps = conn.prepareStatement(giveUpSql);
            ps.setInt(1, userId);
            changed += ps.executeUpdate();
            return changed;			//无接收
        } catch (Exception e) {
            throw new RuntimeException("结算计划状态失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 查某个用户的全部计划。
     * 表格需要“已完成次数”，这里用视图 v_plan_progress 直接取。
     */
    public List<SportPlan> findByUser(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SportPlan> list = new ArrayList<SportPlan>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT v.plan_id, v.plan_name, v.target_times, v.done_times, "
                       + "v.start_date, v.end_date, v.status, "
                       + "p.type_id, p.remark, st.type_name "
                       + "FROM v_plan_progress v "//左表
                       + "INNER JOIN sport_plan p ON p.plan_id = v.plan_id "//内连接
                       + "LEFT JOIN sport_type st ON st.type_id = p.type_id "//左连接，找不到时保留左边的行，左连接和右边的表连接不上时，
																			//保留左边表的那一行，然后根据形成表的每一列填入SELECT里写的列，因为连接不上，列数量比哪一行的数量多，自动填入null
                       + "WHERE v.user_id = ? ORDER BY v.plan_id DESC";//降序
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                SportPlan plan = new SportPlan();
                plan.setPlanId(rs.getInt("plan_id"));
                plan.setUserId(userId);
                plan.setPlanName(rs.getString("plan_name"));
                plan.setTypeId(getIntOrNull(rs, "type_id"));
                plan.setTargetTimes(rs.getInt("target_times"));
                plan.setDoneTimes(rs.getInt("done_times"));
                plan.setStartDate(rs.getDate("start_date"));
                plan.setEndDate(rs.getDate("end_date"));
                plan.setStatus(rs.getString("status"));
                plan.setRemark(rs.getString("remark"));
                plan.setTypeName(rs.getString("type_name"));
                list.add(plan);
            }
        } catch (Exception e) {
            throw new RuntimeException("查询计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 按 id 查一个计划（打卡时校验日期范围用）。
     * 查不到返回 null。
     */
    public SportPlan findById(int planId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT p.plan_id, p.user_id, p.plan_name, p.type_id, p.target_times, "
                       + "p.start_date, p.end_date, p.status, p.remark, st.type_name, "
                       + "(SELECT COUNT(*) FROM sport_record r WHERE r.plan_id = p.plan_id) AS done_times "
                       + "FROM sport_plan p LEFT JOIN sport_type st ON st.type_id = p.type_id "
                       + "WHERE p.plan_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, planId);
            rs = ps.executeQuery();
            if (rs.next()) {
                SportPlan plan = new SportPlan();
                plan.setPlanId(rs.getInt("plan_id"));
                plan.setUserId(rs.getInt("user_id"));
                plan.setPlanName(rs.getString("plan_name"));
                plan.setTypeId(getIntOrNull(rs, "type_id"));
                plan.setTargetTimes(rs.getInt("target_times"));
                plan.setDoneTimes(rs.getInt("done_times"));
                plan.setStartDate(rs.getDate("start_date"));
                plan.setEndDate(rs.getDate("end_date"));
                plan.setStatus(rs.getString("status"));
                plan.setRemark(rs.getString("remark"));
                plan.setTypeName(rs.getString("type_name"));
                return plan;
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("查询计划失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private Integer getIntOrNull(ResultSet rs, String column) throws Exception {
        int value = rs.getInt(column);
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
}
