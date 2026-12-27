package sport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * 体重记录表的数据库操作。
 */
public class WeightLogDao {

    /** 新增一条体重记录 */
    public int insert(WeightLog log) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "INSERT INTO weight_log (user_id, weight, log_date, remark) VALUES (?, ?, ?, ?)";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, log.getUserId());
            ps.setDouble(2, log.getWeight());
            ps.setDate(3, new Date(log.getLogDate().getTime()));
            ps.setString(4, log.getRemark());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("记录体重失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 查最近 10 条体重记录 */
    public List<WeightLog> findRecent(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<WeightLog> list = new ArrayList<WeightLog>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT TOP 10 * FROM weight_log WHERE user_id = ? "
                       + "ORDER BY log_date DESC, log_id DESC";//两个降序保证最新的在前
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                WeightLog log = new WeightLog();
                log.setLogId(rs.getInt("log_id"));
                log.setUserId(rs.getInt("user_id"));
                log.setWeight(rs.getDouble("weight"));
                log.setLogDate(rs.getDate("log_date"));
                log.setRemark(rs.getString("remark"));//会返回null，天生能装 null
                list.add(log);
            }
        } catch (Exception e) {
            throw new RuntimeException("查询体重记录失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 删除一条体重记录 */
    public int delete(int logId) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "DELETE FROM weight_log WHERE log_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, logId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除体重记录失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 删除这个用户的全部体重记录（注销账号时用）。
     * 连接由 Service 的事务统一管理，所以这里只关自己的语句，不关连接。
     */
    public int deleteByUserId(int userId, Connection conn) throws Exception {
        String sql = "DELETE FROM weight_log WHERE user_id = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    /** 查最早的一条体重（算“减了多少”要拿它当起点），没有记录返回 -1 */
    public double findFirstWeight(int userId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT TOP 1 weight FROM weight_log WHERE user_id = ? "
                       + "ORDER BY log_date ASC, log_id ASC";;//两个升序保证最早的在前
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getDouble("weight");
            }
            return -1;
        } catch (Exception e) {
            throw new RuntimeException("查询初始体重失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }
}
