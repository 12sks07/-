package sport;

import java.security.MessageDigest;
import java.sql.Connection;

/**
 * 用户业务类：登录、注册、改资料、改密码、注销账号。
 * 界面不直接调用 Dao，而是调用这里，好处是规则（校验、加密）只写一遍。
 */
public class UserService {

    private UserDao userDao = new UserDao();
    private SportPlanDao planDao = new SportPlanDao();
    private SportRecordDao recordDao = new SportRecordDao();
    private WeightLogDao weightLogDao = new WeightLogDao();

    /**
     * 把明文密码算成 64 位字符串（SHA-256）。
     * 数据库里存的是这个结果，别人拿到数据库也看不到原始密码。
     */
    public String encrypt(String plain) {
        try {
            String text = plain + "sport@2026";   // 后面加一段固定文字，叫“盐”
            MessageDigest md = MessageDigest.getInstance("SHA-256");		///SHA-256 的产出：一共 32 个位置，32字节
            byte[] bytes = md.digest(text.getBytes("UTF-8"));				//数组里的每个位置永远是 8 位，32 × 8 = 256 位
            StringBuffer sb = new StringBuffer();
            for (int i = 0; i < bytes.length; i++) {
                String hex = Integer.toHexString(bytes[i] & 0xff);//把一个 int 整数，转成 十六进制（hex）字符串，bytes[i] & 0xff清理数据，防干扰
                if (hex.length() == 1) {
                    sb.append("0");				//保证严格64位
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("密码加密失败：" + e.getMessage());
        }
    }

    /** 登录：账号密码都对才返回用户对象 */
    public User login(String username, String password) {
        if (username == null || username.trim().equals("")) {	//去掉字符串开头和结尾的“空白字符”
            throw new RuntimeException("请输入账号");
        }
        if (password == null || password.equals("")) {
            throw new RuntimeException("请输入密码");
        }
        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            throw new RuntimeException("账号不存在，请先注册");
        }
        if (!encrypt(password).equals(user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        return user;
    }

    /** 注册：校验通过后写入数据库，返回新用户对象 */
    public User register(String username, String password, String confirmPassword,
                         String nickname, String gender,
                         Double height, Double weight, Double targetWeight) {
        if (username == null || username.trim().length() < 3) {
            throw new RuntimeException("账号至少 3 个字符");
        }
        if (password == null || password.length() < 6) {
            throw new RuntimeException("密码至少 6 位");
        }
        if (!password.equals(confirmPassword)) {
            throw new RuntimeException("两次输入的密码不一致");
        }
        if (userDao.findByUsername(username.trim()) != null) {
            throw new RuntimeException("这个账号已经被注册了");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(encrypt(password));
        if (nickname == null || nickname.trim().equals("")) {
            user.setNickname(username.trim());
        } else {
            user.setNickname(nickname.trim());
        }
        user.setGender(gender);
        user.setHeight(height);
        user.setWeight(weight);
        user.setTargetWeight(targetWeight);
        userDao.insert(user);

        // 插入后再查一次，拿到数据库生成的 user_id
        return userDao.findByUsername(username.trim());
    }

    /** 保存个人资料 */
    public void updateProfile(User user) {
        if (user.getNickname() == null || user.getNickname().trim().equals("")) {
            throw new RuntimeException("昵称不能为空");
        }
        if (user.getHeight() != null && (user.getHeight() < 100 || user.getHeight() > 250)) {
            throw new RuntimeException("身高要在 100 ~ 250 之间");		//double和null比不了
        }
        if (user.getWeight() != null && (user.getWeight() < 20 || user.getWeight() > 300)) {
            throw new RuntimeException("体重要在 20 ~ 300 之间");
        }
        if (user.getTargetWeight() != null && (user.getTargetWeight() < 20 || user.getTargetWeight() > 300)) {
            throw new RuntimeException("目标体重要在 20 ~ 300 之间");
        }
        userDao.updateProfile(user);
    }

    /** 修改密码：先核对旧密码，再写新密码 */
    public void changePassword(User user, String oldPassword, String newPassword, String confirmPassword) {
        if (!encrypt(oldPassword).equals(user.getPassword())) {
            throw new RuntimeException("旧密码不对");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new RuntimeException("新密码至少 6 位");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new RuntimeException("两次输入的新密码不一致");
        }
        String encrypted = encrypt(newPassword);
        userDao.updatePassword(user.getUserId(), encrypted);
        user.setPassword(encrypted);
    }

    /**
     * 注销账号：把这个用户的打卡、体重、计划、账号本身全部删掉。
     *
     * 四步删除必须包在同一个事务里，任何一步失败就整体回滚，
     * 不能出现“打卡删了、计划还在”这种残缺数据。
     * 顺序也不能反：先删子表，最后删用户本身，否则会撞外键约束。
     *
     * 事务的三件事：关自动提交 → 依次执行 → 成功才 commit，出错 rollback。
     */
    public void deleteAccount(int userId) {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);                     // 1、关掉自动提交，事务开始

            recordDao.deleteByUserId(userId, conn);        // 2、先删打卡记录
            weightLogDao.deleteByUserId(userId, conn);     // 3、再删体重记录
            planDao.deleteByUserId(userId, conn);          // 4、再删运动计划
            userDao.deleteUser(userId, conn);              // 5、最后删账号本身

            conn.commit();                                 // 6、四步都成功，一起生效
        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (Exception ex) { }   // 出错全部撤回
            }
            throw new RuntimeException("注销失败，数据已全部撤回：" + e.getMessage());
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (Exception ex) { }
                DBUtil.close(null, null, conn);
            }
        }
    }
}
