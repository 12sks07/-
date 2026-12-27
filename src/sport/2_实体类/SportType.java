package sport;

/**
 * 运动类型实体类，对应 sport_type 表。
 * 这张表是“字典表”，把跑步、游泳这些固定选项集中存放，
 * 其它表只存 type_id，不用重复存名字。
 */
public class SportType {

    private int typeId;
    private String typeName;
    private String unit;
    private double caloriePerMin;

    public int getTypeId() {
        return typeId;
    }

    public void setTypeId(int typeId) {
        this.typeId = typeId;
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

    public double getCaloriePerMin() {
        return caloriePerMin;
    }

    public void setCaloriePerMin(double caloriePerMin) {
        this.caloriePerMin = caloriePerMin;
    }

    /** 下拉框显示文字时，直接用运动名称 */
    public String toString() {
        return typeName;
    }
}
