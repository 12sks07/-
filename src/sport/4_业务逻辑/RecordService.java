package sport;

import java.util.Date;
import java.util.List;

/**
 * 打卡业务类。
 * 核心是 calcCalorie 这个热量公式，答辩一般会问这里。
 */
public class RecordService {

    private SportRecordDao recordDao = new SportRecordDao();
    private SportTypeDao typeDao = new SportTypeDao();
    private SportPlanDao planDao = new SportPlanDao();

    /**
     * 算热量：每分钟参考消耗 × 时长（分钟）× (当前体重 ÷ 65)，保留 1 位小数。
     * 体重越重，做同样的运动消耗越多，所以要乘这个系数。
     */
    public double calcCalorie(int typeId, double durationMin, Double weight) {
        SportType type = typeDao.findById(typeId);
        if (type == null) {
            throw new RuntimeException("运动类型不存在");
        }
        double factor = 1.0;
        if (weight != null && weight > 0) {
            factor = weight / 65.0;
        }
        double calorie = type.getCaloriePerMin() * durationMin * factor;
        // 四舍五入到 1 位小数
        return Math.round(calorie * 10) / 10.0;
    }

    /** 新增一条打卡：先校验，再算热量，最后存库 */
    public void addRecord(User user, int typeId, Integer planId, double durationMin,
                          Double amount, Date recordTime, String remark) {
        if (durationMin <= 0) {
            throw new RuntimeException("运动时长要大于 0");
        }
        if (durationMin > 1440) {
            throw new RuntimeException("运动时长不能超过一天（1440 分钟）");
        }

        // 挂了计划才做这两条检查：打卡日期不能跑出计划周期，同一天不能重复打卡
        if (planId != null) {
            SportPlan plan = checkPlanPeriod(planId, recordTime);
            int sameDay = recordDao.countByPlanAndDate(planId, new java.sql.Date(recordTime.getTime()));
            if (sameDay > 0) {
                throw new RuntimeException("「" + plan.getPlanName() + "」这一天已经打过卡了，"
                        + "同一个计划一天只记一次");
            }
        }

        SportRecord record = new SportRecord();
        record.setUserId(user.getUserId());
        record.setTypeId(typeId);
        record.setPlanId(planId);
        record.setDurationMin(durationMin);
        record.setAmount(amount);
        record.setCalorie(calcCalorie(typeId, durationMin, user.getWeight()));
        record.setRecordTime(recordTime);
        record.setRemark(remark);
        recordDao.insert(record);

        // 打卡存进去之后顺手结算一次：这条记录挂的计划要是够次数了，
        // 就自动改成“已完成”，不用用户再手动点按钮。
        autoFinishPlan(planId);
    }

    /** 修改打卡：改了类型或时长，热量要重新算 */
    public void updateRecord(User user, SportRecord record, int typeId, Integer planId,
                             double durationMin, Double amount, Date recordTime, String remark) {
        if (durationMin <= 0 || durationMin > 1440) {
            throw new RuntimeException("运动时长要在 1 ~ 1440 分钟之间");
        }

        // 改打卡时同样要求日期在计划周期内；
        // 这里不查“同一天是否重复”，因为自己这条记录本来就在那一天
        if (planId != null) {
            checkPlanPeriod(planId, recordTime);
        }

        record.setTypeId(typeId);
        record.setPlanId(planId);
        record.setDurationMin(durationMin);
        record.setAmount(amount);
        record.setCalorie(calcCalorie(typeId, durationMin, user.getWeight()));
        record.setRecordTime(recordTime);
        record.setRemark(remark);
        recordDao.update(record);

        // 打卡可能被改挂到别的计划上，那条新计划也许就够次数了，同样结算一次
        autoFinishPlan(planId);
    }

    /**
     * 打卡日期必须落在计划的起止日期之内。
     * 只按“日”比较，不看时分秒（今天最后一分钟打卡也该算今天）。
     * 返回这条打卡挂的那个计划，方便调用方拿计划名做提示。
     */
    private SportPlan checkPlanPeriod(Integer planId, Date recordTime) {
        if (recordTime == null) {
            throw new RuntimeException("请填写打卡时间");
        }
        SportPlan plan = planDao.findById(planId);
        if (plan == null) {
            throw new RuntimeException("这条打卡要挂的计划不存在，可能已经被删掉了");
        }
        if (plan.getStartDate() == null || plan.getEndDate() == null) {
            return plan;
        }
        java.sql.Date day = new java.sql.Date(recordTime.getTime());
        java.sql.Date start = new java.sql.Date(plan.getStartDate().getTime());//Date接收毫秒数
        java.sql.Date end = new java.sql.Date(plan.getEndDate().getTime());
        if (day.before(start) || day.after(end)) {
            throw new RuntimeException("打卡日期要在计划周期内（" + start + " 到 " + end
                    + "），你填的是 " + day);
        }
        return plan;
    }

    /**
     * 结算这条打卡挂的计划。
     * 用 try 包住是因为：打卡本身已经写进库了，结算只是“顺手做的好事”，
     * 万一这句话出错，不该让用户看到“打卡失败”（其实已经成功了）。
     */
    private void autoFinishPlan(Integer planId) {
        try {
            if (planId != null) {
                planDao.autoFinishIfDone(planId);
            }
        } catch (Exception e) {
            System.err.println("自动结算计划状态失败：" + e.getMessage());
        }
    }

    /** 删除打卡 */
    public void deleteRecord(int recordId) {
        recordDao.delete(recordId);
    }

    /** 查某个月的全部打卡 */
    public List<SportRecord> listByMonth(int userId, int year, int month) {
        return recordDao.findByMonth(userId, year, month);
    }

    /** 查最近 8 条打卡 */
    public List<SportRecord> listRecent(int userId) {
        return recordDao.findRecent(userId);
    }
}
