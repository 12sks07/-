 package sport;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 统计业务类：首页的四个数字、连续打卡、类型分布（调存储过程）、体重与目标进度。
 */
public class ReportService {

    private SportRecordDao recordDao = new SportRecordDao();
    private WeightLogDao weightDao = new WeightLogDao();
    private UserDao userDao = new UserDao();

    /** 今天：{次数, 分钟, 热量} */
    public double[] today(int userId) {
        return recordDao.sumToday(userId);
    }

    /** 近 7 天：{次数, 分钟, 热量} */
    public double[] last7Days(int userId) {
        return recordDao.sumLast7Days(userId);
    }

    /** 某个月：{次数, 分钟, 热量}（查的是视图 v_month_stat） */
    public double[] month(int userId, int year, int month) {
        return recordDao.sumByMonth(userId, year, month);
    }

    /**
     * 连续打卡天数：从今天往前一天一天数，哪天没打卡就停。
     * 今天还没打卡的话，从昨天开始数（说明“连续”到昨天为止）。
     */
    public int streakDays(int userId) {
        List<String> dates = recordDao.findRecordDates(userId);
        if (dates.size() == 0) {
            return 0;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        Calendar day = Calendar.getInstance();
        if (!dates.contains(fmt.format(day.getTime()))) {
            day.add(Calendar.DAY_OF_MONTH, -1);
        }
        int count = 0;
        while (dates.contains(fmt.format(day.getTime()))) {
            count = count + 1;
            day.add(Calendar.DAY_OF_MONTH, -1);
        }
        return count;
    }

    /**
     * 某个月的运动类型分布，调用存储过程 sp_type_stat。
     * 返回可以直接塞进表格的数据，每行是：{运动名称, 次数, 分钟, 热量}
     */
    public Object[][] typeStat(int userId, int year, int month) {
        Connection conn = null;
        CallableStatement cs = null;
        ResultSet rs = null;
        List<Object[]> rows = new ArrayList<Object[]>();
        try {
            conn = DBUtil.getConnection();
            String sql = "{call sp_type_stat(?, ?, ?)}";// 外面必须用大括号 {} 包起来，里面用 call 开头
            cs = conn.prepareCall(sql);
            cs.setInt(1, userId);
            cs.setInt(2, year);
            cs.setInt(3, month);
            rs = cs.executeQuery();
            while (rs.next()) {
                rows.add(new Object[] {
                        rs.getString("type_name"),
                        String.valueOf(rs.getInt("times")),
                        String.format("%.1f", rs.getDouble("total_minutes")),
                        String.format("%.1f", rs.getDouble("total_calorie"))
                });
            }
        } catch (Exception e) {
            throw new RuntimeException("统计运动类型失败：" + e.getMessage());
        } finally {
            DBUtil.close(rs, cs, conn);
        }
        Object[][] data = new Object[rows.size()][];
        for (int i = 0; i < rows.size(); i++) {
            data[i] = rows.get(i);
        }
        return data;
    }

    /** 最近的体重记录 */
    public List<WeightLog> weightList(int userId) {
        return weightDao.findRecent(userId);
    }

    /**
     * 减重目标完成百分比。
     * 算法：(最初体重 - 当前体重) ÷ (最初体重 - 目标体重) × 100
     * 没设目标或没有体重记录时返回 -1，界面显示“未设置目标”。
     */
    public int goalPercent(User user) {
        if (user.getWeight() == null || user.getTargetWeight() == null) {
            return -1;
        }
        double start = weightDao.findFirstWeight(user.getUserId());
        if (start <= 0) {
            return -1;
        }
        double total = start - user.getTargetWeight();
        if (total <= 0) {
            return -1;
        }
        double done = start - user.getWeight();
        int percent = (int) Math.round(done / total * 100);
        if (percent < 0) {
            percent = 0;
        }
        if (percent > 100) {
            percent = 100;
        }
        return percent;
    }

    /** 记录体重：同时更新体重记录表和用户表的当前体重 */
    public void addWeight(User user, double weight, Date logDate, String remark) {
        if (weight < 20 || weight > 300) {
            throw new RuntimeException("体重要在 20 ~ 300 之间");
        }
        WeightLog log = new WeightLog();
        log.setUserId(user.getUserId());
        log.setWeight(weight);
        log.setLogDate(logDate);
        log.setRemark(remark);
        weightDao.insert(log);

        userDao.updateWeight(user.getUserId(), weight);//更新数据库层面
        user.setWeight(weight);//随即将user类的体重更新，在Java层面更新
    }

    /** 删除一条体重记录 */
    public void deleteWeight(int logId) {
        weightDao.delete(logId);
    }
}
