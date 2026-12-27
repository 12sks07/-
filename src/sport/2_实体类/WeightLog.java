package sport;

import java.util.Date;

/**
 * 体重记录实体类，对应 weight_log 表。
 * 用户表里只存“当前体重”，历史变化存在这张表里，才能画出趋势。
 */
public class WeightLog {

    private int logId;
    private int userId;
    private double weight;
    private Date logDate;
    private String remark;

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public Date getLogDate() {
        return logDate;
    }

    public void setLogDate(Date logDate) {
        this.logDate = logDate;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
