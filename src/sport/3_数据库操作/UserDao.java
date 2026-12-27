package sport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;

/**
 * 用户表的数据库操作。
 * 每个方法都是：拿连接 -> 写 SQL -> 执行 -> 关连接。
 * 出错时抛 RuntimeException，把错误信息带给界面显示。
 */
public class UserDao {

    /** 按账号查用户，查不到返回 null */
    public User findByUsername(String username) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "SELECT * FROM user_info WHERE username = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            if (rs.next()) {
                return toUser(rs);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("查询用户失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 新增用户，返回受影响的行数（1 表示成功） */
    public int insert(User user) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "INSERT INTO user_info (username, password, nickname, gender, height, weight, target_weight) "
                       + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            ps = conn.prepareStatement(sql);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getNickname());
            ps.setString(4, user.getGender());
            setDoubleOrNull(ps, 5, user.getHeight());
            setDoubleOrNull(ps, 6, user.getWeight());
            setDoubleOrNull(ps, 7, user.getTargetWeight());
            return ps.executeUpdate();//数据库里有多少行数据被影响了
        } catch (Exception e) {
            throw new RuntimeException("注册失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 修改个人资料（昵称、性别、身高、体重、目标体重、手机） **/
	//ps.set不能放入null
    public int updateProfile(User user) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE user_info SET nickname = ?, gender = ?, height = ?, "
                       + "weight = ?, target_weight = ?, phone = ? WHERE user_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, user.getNickname());
            ps.setString(2, user.getGender());
            setDoubleOrNull(ps, 3, user.getHeight());//ps的user.get如果是null，ps装基本数据类型null，double装不下
            setDoubleOrNull(ps, 4, user.getWeight());
            setDoubleOrNull(ps, 5, user.getTargetWeight());
            ps.setString(6, user.getPhone());
            ps.setInt(7, user.getUserId());
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("保存资料失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 修改密码 */
    public int updatePassword(int userId, String password) {//已经是密文了
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE user_info SET password = ? WHERE user_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, password);
            ps.setInt(2, userId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改密码失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /** 只更新体重（记录体重时顺便同步用户表的当前体重） */
    public int updateWeight(int userId, double weight) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            String sql = "UPDATE user_info SET weight = ? WHERE user_id = ?";
            ps = conn.prepareStatement(sql);
            ps.setDouble(1, weight);
            ps.setInt(2, userId);
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("更新体重失败：" + e.getMessage());
        } finally {
            DBUtil.close(null, ps, conn);
        }
    }

    /**
     * 删除用户（只在“注销账号”的事务里调用）。
     * 连接是 Service 传进来的，要由它统一提交或回滚，
     * 所以这里只关自己的语句，绝对不能把连接关掉。
     */
	 //连接必须是同一条，事务才成立，所以将连接一并传入
    public int deleteUser(int userId, Connection conn) throws Exception {
        String sql = "DELETE FROM user_info WHERE user_id = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    /** 把结果集的一行转成 User 对象 */
	//re.get遇到null转化成0.0
    private User toUser(ResultSet rs) throws Exception {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setNickname(rs.getString("nickname"));
        user.setGender(rs.getString("gender"));
        user.setHeight(getDoubleOrNull(rs, "height"));//判断是不是null
        user.setWeight(getDoubleOrNull(rs, "weight"));//判断是不是null
        user.setTargetWeight(getDoubleOrNull(rs, "target_weight"));//判断是不是null
        user.setPhone(rs.getString("phone"));
        user.setRegTime(rs.getTimestamp("reg_time"));
        return user;
    }

    /** 从结果集取小数，为空时返回 null */
    private Double getDoubleOrNull(ResultSet rs, String column) throws Exception {
        double value = rs.getDouble(column);
        if (rs.wasNull()) {//检查值是不是null转化成的0.0
            return null;
        }
        return value;
    }

    /** 往 SQL 里放小数，为空时写 NULL */
    private void setDoubleOrNull(PreparedStatement ps, int index, Double value) throws Exception {
        if (value == null) {
            ps.setNull(index, Types.DECIMAL);
        } else {
            ps.setDouble(index, value);
        }
    }
}
