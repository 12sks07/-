package sport;

import java.util.Date;

/**
 * 打卡记录实体类，对应 sport_record 表。
 * 后面三个字段（typeName、unit、planName）数据库里没有，
 * 是从别的表查出来给界面显示用的，方便表格直接取值。
 */
public class SportRecord {

    private int recordId;
    private int userId;
    private int typeId;
    private Integer planId;
    private double durationMin;
    private Double amount;
    private double calorie;
    private Date recordTime;
    private String remark;

    private String typeName;   // 运动名称（显示用）	数据库只存了id，通过id找到对应名称
    private String unit;       // 单位（显示用）	数据库只存数量没有对应单位，通过id，找到sport_type里找对应运动的单位
    private String planName;   // 计划名称（显示用）	数据库只存了id，通过id找到对应名称

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getTypeId() {
        return typeId;
    }

    public void setTypeId(int typeId) {
        this.typeId = typeId;
    }

    public Integer getPlanId() {
        return planId;
    }

    public void setPlanId(Integer planId) {
        this.planId = planId;
    }

    public double getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(double durationMin) {
        this.durationMin = durationMin;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public double getCalorie() {
        return calorie;
    }

    public void setCalorie(double calorie) {
        this.calorie = calorie;
    }

    public Date getRecordTime() {
        return recordTime;
    }

    public void setRecordTime(Date recordTime) {
        this.recordTime = recordTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }
}
