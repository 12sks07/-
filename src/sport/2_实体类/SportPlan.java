package sport;

import java.util.Date;

/**
 * 运动计划实体类，对应 sport_plan 表。
 * doneTimes（已完成次数）不在表里，是从视图 v_plan_progress 查出来的。
 */
public class SportPlan {

    private int planId;
    private int userId;
    private String planName;
    private Integer typeId;
    private int targetTimes;
    private Date startDate;
    private Date endDate;
    private String status;
    private String remark;

    private int doneTimes;      // 已完成次数（显示用）
    private String typeName;    // 运动名称（显示用）	数据库只存了id，通过id找到对应名称

    public int getPlanId() {
        return planId;
    }

    public void setPlanId(int planId) {
        this.planId = planId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public Integer getTypeId() {
        return typeId;
    }

    public void setTypeId(Integer typeId) {
        this.typeId = typeId;
    }

    public int getTargetTimes() {
        return targetTimes;
    }

    public void setTargetTimes(int targetTimes) {
        this.targetTimes = targetTimes;
    }

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public int getDoneTimes() {
        return doneTimes;
    }

    public void setDoneTimes(int doneTimes) {
        this.doneTimes = doneTimes;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    /** 完成百分比，界面表格里直接用 */
    public int getPercent() {
        if (targetTimes <= 0) {
            return 0;
        }
        int percent = doneTimes * 100 / targetTimes;
        if (percent > 100) {
            percent = 100;
        }
        return percent;
    }
}
