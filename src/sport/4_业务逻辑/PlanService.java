package sport;

import java.util.Date;
import java.util.List;

/**
 * 计划业务类：新建、修改、删除、改状态、查询。
 */
public class PlanService {

    private SportPlanDao planDao = new SportPlanDao();
    private SportRecordDao recordDao = new SportRecordDao();

    /** 新建计划 */
    public void createPlan(int userId, String planName, Integer typeId, int targetTimes,
                           Date startDate, Date endDate, String remark) {
        if (planName == null || planName.trim().equals("")) {
            throw new RuntimeException("计划名称不能为空");
        }
        if (targetTimes < 1) {
            throw new RuntimeException("目标次数至少 1 次");
        }
        if (endDate.before(startDate)) {
            throw new RuntimeException("结束日期不能早于开始日期");
        }
        SportPlan plan = new SportPlan();
        plan.setUserId(userId);
        plan.setPlanName(planName.trim());
        plan.setTypeId(typeId);
        plan.setTargetTimes(targetTimes);
        plan.setStartDate(startDate);
        plan.setEndDate(endDate);
        plan.setRemark(remark);
        planDao.insert(plan);
    }

    /** 修改计划 */
    public void updatePlan(SportPlan plan, String planName, Integer typeId, int targetTimes,
                           Date startDate, Date endDate, String remark) {
        if (planName == null || planName.trim().equals("")) {
            throw new RuntimeException("计划名称不能为空");
        }
        if (targetTimes < 1) {
            throw new RuntimeException("目标次数至少 1 次");
        }
        if (endDate.before(startDate)) {
            throw new RuntimeException("结束日期不能早于开始日期");
        }
        plan.setPlanName(planName.trim());
        plan.setTypeId(typeId);
        plan.setTargetTimes(targetTimes);
        plan.setStartDate(startDate);
        plan.setEndDate(endDate);
        plan.setRemark(remark);
        planDao.update(plan);
    }

    /**
     * 删除计划。
     * 如果这个计划下面已经有打卡记录，数据库会报外键错误，
     * 所以这里先查一下，给用户一句看得懂的提示。
     */
    public void deletePlan(int planId) {
        int count = recordDao.countByPlan(planId);
        if (count > 0) {
            throw new RuntimeException("这个计划下已经有 " + count + " 条打卡记录，不能直接删除");
        }
        planDao.delete(planId);
    }

    /** 改计划状态（界面上“标记已完成 / 标记已放弃”两个按钮调的就是这个） */
    public void updateStatus(int planId, String status) {
        // 标“已完成”之前先看打够了没有：
        // 次数没到就标完成，会出现“3/10 次 已完成”这种自相矛盾的数据
        if ("已完成".equals(status)) {
            SportPlan plan = planDao.findById(planId);
            if (plan == null) {
                throw new RuntimeException("这个计划已经不存在了");
            }
            if (plan.getDoneTimes() < plan.getTargetTimes()) {
                throw new RuntimeException("「" + plan.getPlanName() + "」才完成 "
                        + plan.getDoneTimes() + "/" + plan.getTargetTimes()
                        + " 次，还没打够，不能标记为已完成");
            }
        }
        // “已放弃”不拦：不想练了随时可以放弃，这是合理操作
        planDao.updateStatus(planId, status);
    }

    /**
     * 打开计划页时调：把该结算的计划结算掉
     * （打够的变已完成，过期没打够的变已放弃）。返回改了有几条。
     */
    public int settlePlans(int userId) {
        return planDao.settleOneUser(userId);
    }

    /** 查某个用户的全部计划 */
    public List<SportPlan> listByUser(int userId) {
        return planDao.findByUser(userId);
    }

    /** 查“进行中”的计划，打卡界面只显示这些 */
    public List<SportPlan> listActive(int userId) {
        List<SportPlan> all = planDao.findByUser(userId);
        List<SportPlan> active = new java.util.ArrayList<SportPlan>();
        for (int i = 0; i < all.size(); i++) {
            SportPlan plan = all.get(i);
            if ("进行中".equals(plan.getStatus())) {
                active.add(plan);
            }
        }
        return active;
    }
}
