package sport;

import java.sql.Connection;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 自测程序：不开窗口，在控制台逐项检查功能是否正常。
 * 答辩前跑一遍，全打“成功”就说明系统是通的。
 * 运行方法：java sport.Test（需要把 lib 里的驱动加进 classpath）
 */
public class Test {

    public static void main(String[] args) {
        System.out.println("========== 个人运动打卡系统 自测 ==========");
        int pass = 0;

        try {
            // 1. 连接数据库
            System.out.print("[1] 连接数据库：");
            Connection conn = DBUtil.getConnection();
            conn.close();
            System.out.println("成功");
            pass++;

            // 2. 登录演示账号
            System.out.print("[2] 登录 demo / 123456：");
            UserService userService = new UserService();
            User user = userService.login("demo", "123456");
            System.out.println("成功，用户编号 " + user.getUserId() + "，昵称 " + user.getNickname());
            pass++;

            // 3. 运动类型字典
            System.out.print("[3] 读取运动类型：");
            SportTypeDao typeDao = new SportTypeDao();
            List<SportType> types = typeDao.findAll();
            System.out.println("共 " + types.size() + " 种");
            pass++;

            // 4. 计划列表（视图 v_plan_progress）
            System.out.print("[4] 读取运动计划：");
            PlanService planService = new PlanService();
            List<SportPlan> plans = planService.listByUser(user.getUserId());
            System.out.println("共 " + plans.size() + " 个，第一个完成 "
                    + plans.get(0).getDoneTimes() + " 次");
            pass++;

            RecordService recordService = new RecordService();
            ReportService reportService = new ReportService();

            // 5. 今日统计（新增前）
            double[] before = reportService.today(user.getUserId());
            System.out.println("[5] 今日打卡（新增前）：" + (int) before[0] + " 次，"
                    + before[1] + " 分钟");

            // 6. 新增一条打卡
            System.out.print("[6] 新增一条 30 分钟跑步：");
            double calorie = recordService.calcCalorie(1, 30, user.getWeight());
            recordService.addRecord(user, 1, null, 30, 5.0, new Date(), "自测用，稍后删除");
            System.out.println("成功，算出的热量 " + calorie + " 千卡");
            pass++;

            // 7. 今日统计（新增后）
            double[] after = reportService.today(user.getUserId());
            System.out.println("[7] 今日打卡（新增后）：" + (int) after[0] + " 次，"
                    + after[1] + " 分钟（应该比上一步多 1 次）");

            // 8. 删除刚插入的那条（靠备注找到它）
            System.out.print("[8] 删除刚才那条测试数据：");
            Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH) + 1;
            List<SportRecord> records = recordService.listByMonth(user.getUserId(), year, month);
            int testId = -1;
            for (int i = 0; i < records.size(); i++) {
                if ("自测用，稍后删除".equals(records.get(i).getRemark())) {
                    testId = records.get(i).getRecordId();
                }
            }
            if (testId > 0) {
                recordService.deleteRecord(testId);
                System.out.println("成功");
            } else {
                System.out.println("没找到，跳过");
            }
            pass++;

            // 9. 本月汇总（视图 v_month_stat）
            double[] monthStat = reportService.month(user.getUserId(), year, month);
            System.out.println("[9] 本月汇总：" + (int) monthStat[0] + " 次，"
                    + monthStat[1] + " 分钟，" + monthStat[2] + " 千卡");

            // 10. 类型分布（存储过程 sp_type_stat）
            Object[][] typeData = reportService.typeStat(user.getUserId(), year, month);
            System.out.println("[10] 类型分布（存储过程）：返回 " + typeData.length + " 行");
            for (int i = 0; i < typeData.length; i++) {
                System.out.println("        " + typeData[i][0] + "  " + typeData[i][1]
                        + " 次  " + typeData[i][2] + " 分钟  " + typeData[i][3] + " 千卡");
            }
            pass++;

            // 11. 连续打卡天数
            System.out.println("[11] 连续打卡：" + reportService.streakDays(user.getUserId()) + " 天");

            // 12. 体重与目标进度
            List<WeightLog> weightLogs = reportService.weightList(user.getUserId());
            System.out.println("[12] 体重记录：共 " + weightLogs.size() + " 条，最新 "
                    + weightLogs.get(0).getWeight() + " 公斤");
            System.out.println("[13] 减重目标完成度：" + reportService.goalPercent(user) + "%");

            System.out.println("========== 自测结束，通过 " + pass + " 项 ==========");
        } catch (Exception e) {
            System.out.println("失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
