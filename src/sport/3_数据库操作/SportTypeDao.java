package sport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * 运动类型（字典表）的数据库操作。
 * 只有两个方法：查全部（给下拉框用）、按编号查一个（算热量用）。
 */
public class SportTypeDao {

    /** 查出全部运动类型 */
    public List<SportType> findAll() {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SportType> list = new ArrayList<SportType>();
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT * FROM sport_type ORDER BY type_id";//从小到大，默认升序
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toSportType(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("查询运动类型失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 按编号查一个运动类型，查不到返回 null */
    public SportType findById(int typeId) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT * FROM sport_type WHERE type_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setInt(1, typeId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return toSportType(rs);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("查询运动类型失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private SportType toSportType(ResultSet rs) throws Exception {
        SportType type = new SportType();
        type.setTypeId(rs.getInt("type_id"));
        type.setTypeName(rs.getString("type_name"));
        type.setUnit(rs.getString("unit"));
        type.setCaloriePerMin(rs.getDouble("calorie_per_min"));
        return type;
    }
}
