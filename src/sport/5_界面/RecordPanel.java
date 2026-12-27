package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 打卡记录页面：按月份查列表，可以新增、修改、删除。
 * 新增和修改共用同一个表单方法 showForm()，少写一遍代码。
 */
public class RecordPanel extends JPanel {

    private MainFrame owner;
    private RecordService recordService = new RecordService();
    private PlanService planService = new PlanService();
    private SportTypeDao typeDao = new SportTypeDao();

    private JComboBox<String> yearBox = new JComboBox<String>();
    private JComboBox<String> monthBox = new JComboBox<String>();
    private DefaultTableModel tableModel;
    private JTable table;
    private JLabel summaryLabel = new JLabel();

    /** 当前表格里显示的数据，修改/删除时要靠它找到对应记录 */
    private List<SportRecord> currentList = new ArrayList<SportRecord>();

    public RecordPanel(MainFrame owner) {
        this.owner = owner;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UiStyle.BG);

        // ---------- 顶部工具栏：白条 + 统一按钮 ----------
        JPanel toolBar = UiStyle.bar();
        int thisYear = Calendar.getInstance().get(Calendar.YEAR);
        yearBox.addItem(String.valueOf(thisYear - 1));
        yearBox.addItem(String.valueOf(thisYear));
        yearBox.setSelectedItem(String.valueOf(thisYear));   //默认强行选中今年

        for (int i = 1; i <= 12; i++) {
            monthBox.addItem(String.valueOf(i));
        }
        monthBox.setSelectedItem(String.valueOf(Calendar.getInstance().get(Calendar.MONTH) + 1));	//光标默认停留在当前月份

        JButton queryButton = UiStyle.primaryButton("查询");
        JButton addButton = UiStyle.button("新增打卡");
        JButton editButton = UiStyle.button("修改");
        JButton deleteButton = UiStyle.dangerButton("删除");

        toolBar.add(formLabel("年份："));
        toolBar.add(yearBox);
        toolBar.add(formLabel("月份："));
        toolBar.add(monthBox);
        toolBar.add(queryButton);
        toolBar.add(addButton);
        toolBar.add(editButton);
        toolBar.add(deleteButton);
        add(toolBar, BorderLayout.NORTH);

        // ---------- 中间表格 ----------
        String[] columns = {"编号", "时间", "运动", "时长(分)", "数量", "消耗(千卡)", "所属计划", "备注"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        UiStyle.styleTable(table);   // 表头配色、行高、选中色统一
        add(UiStyle.scroll(table), BorderLayout.CENTER);

        // ---------- 底部汇总 ----------
        summaryLabel.setFont(UiStyle.FONT_BODY);
        summaryLabel.setForeground(UiStyle.MUTED);
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(8, 4, 2, 4));
        add(summaryLabel, BorderLayout.SOUTH);

        // ---------- 按钮事件 ----------
        queryButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                loadList();
            }
        });
        addButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                showForm(null);
            }
        });
        editButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                SportRecord record = getSelectedRecord();
                if (record != null) {
                    showForm(record);
                }
            }
        });
        deleteButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                deleteSelected();
            }
        });
    }

    /** 主界面刷新时调用 */
    public void refreshData() {
        loadList();
    }

    /** 按当前选中的年月，从数据库重新查一遍 */
    private void loadList() {
        int userId = owner.getUser().getUserId();
        int year = Integer.parseInt((String) yearBox.getSelectedItem());
        int month = Integer.parseInt((String) monthBox.getSelectedItem());

        currentList = recordService.listByMonth(userId, year, month);
        tableModel.setRowCount(0);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        double totalCalorie = 0;

        for (int i = 0; i < currentList.size(); i++) {
            SportRecord record = currentList.get(i);
            totalCalorie = totalCalorie + record.getCalorie();
            String amountText = record.getAmount() == null ? "-" :
                    record.getAmount() + " " + record.getUnit();
            String planText = record.getPlanName() == null ? "-" : record.getPlanName();
            String remarkText = record.getRemark() == null ? "" : record.getRemark();

            tableModel.addRow(new Object[] {
                    String.valueOf(record.getRecordId()),
                    format.format(record.getRecordTime()),
                    record.getTypeName(),
                    String.format("%.1f", record.getDurationMin()),
                    amountText,
                    String.format("%.1f", record.getCalorie()),
                    planText,
                    remarkText
            });
        }
        summaryLabel.setText("本月共打卡 " + currentList.size() + " 次，合计消耗 "
                + String.format("%.1f", totalCalorie) + " 千卡");
    }

    /** 取表格里选中的那条记录，没选就提示 */
    private SportRecord getSelectedRecord() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            JOptionPane.showMessageDialog(this, "请先在表格里选中一行");
            return null;
        }
        return currentList.get(row);
    }

    /**
     * 新增/修改共用的表单。
     * oldRecord 为 null 表示新增，否则是修改，要把旧值填进去。
     */
    private void showForm(SportRecord oldRecord) {
        int userId = owner.getUser().getUserId();

        // 运动类型下拉框
        List<SportType> typeList = typeDao.findAll();
        JComboBox<SportType> typeBox = new JComboBox<SportType>();
        for (int i = 0; i < typeList.size(); i++) {
            typeBox.addItem(typeList.get(i));
        }

        // 计划下拉框，第一项是“不关联”
        List<SportPlan> planList = planService.listActive(userId);
        JComboBox<String> planBox = new JComboBox<String>();
        planBox.addItem("不关联计划");
        for (int i = 0; i < planList.size(); i++) {
            planBox.addItem(planList.get(i).getPlanName());
        }

        JTextField durationField = new JTextField("30");
        JTextField amountField = new JTextField();
        JTextField timeField = new JTextField();
        JTextField remarkField = new JTextField();

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        timeField.setText(format.format(new Date()));

        // 修改时把旧数据填进表单
        if (oldRecord != null) {
            for (int i = 0; i < typeList.size(); i++) {
                if (typeList.get(i).getTypeId() == oldRecord.getTypeId()) {
                    typeBox.setSelectedIndex(i);
                }
            }
            durationField.setText(String.valueOf(oldRecord.getDurationMin()));
            if (oldRecord.getAmount() != null) {
                amountField.setText(String.valueOf(oldRecord.getAmount()));
            }
            timeField.setText(format.format(oldRecord.getRecordTime()));
            if (oldRecord.getRemark() != null) {
                remarkField.setText(oldRecord.getRemark());
            }
            if (oldRecord.getPlanId() != null) {
                for (int i = 0; i < planList.size(); i++) {
                    if (planList.get(i).getPlanId() == oldRecord.getPlanId()) {
                        planBox.setSelectedIndex(i + 1);
                    }
                }
            }
        }

        JPanel formPanel = new JPanel(new GridLayout(6, 2, 5, 8));
        formPanel.add(new JLabel("运动类型："));
        formPanel.add(typeBox);
        formPanel.add(new JLabel("时长（分钟）："));
        formPanel.add(durationField);
        formPanel.add(new JLabel("数量（公里/个/组，可不填）："));
        formPanel.add(amountField);
        formPanel.add(new JLabel("时间（yyyy-MM-dd HH:mm）："));
        formPanel.add(timeField);
        formPanel.add(new JLabel("关联计划："));
        formPanel.add(planBox);
        formPanel.add(new JLabel("备注："));
        formPanel.add(remarkField);

        String title = oldRecord == null ? "新增打卡" : "修改打卡";
        int result = JOptionPane.showConfirmDialog(this, formPanel, title,
                JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            SportType type = (SportType) typeBox.getSelectedItem();
            if (type == null) {
                throw new RuntimeException("请选择运动类型");
            }
            int planIndex = planBox.getSelectedIndex();
            Integer planId = null;
            if (planIndex > 0) {
                planId = planList.get(planIndex - 1).getPlanId();
            }

            double duration = Double.parseDouble(durationField.getText().trim());
            Double amount = readDouble(amountField.getText());
            Date recordTime = format.parse(timeField.getText().trim());
            String remark = remarkField.getText();

            if (oldRecord == null) {
                recordService.addRecord(owner.getUser(), type.getTypeId(), planId,
                        duration, amount, recordTime, remark);
                JOptionPane.showMessageDialog(this, "打卡成功，本次消耗 "
                        + recordService.calcCalorie(type.getTypeId(), duration, owner.getUser().getWeight())
                        + " 千卡");
            } else {
                recordService.updateRecord(owner.getUser(), oldRecord, type.getTypeId(), planId,
                        duration, amount, recordTime, remark);
                JOptionPane.showMessageDialog(this, "修改成功");
            }
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 删除选中的打卡 */
    private void deleteSelected() {
        SportRecord record = getSelectedRecord();
        if (record == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "确定要删除这条打卡记录吗？", "确认",
                JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            recordService.deleteRecord(record.getRecordId());
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 工具栏上的小标题，统一字体和颜色 */
    private JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyle.FONT_BODY);
        label.setForeground(UiStyle.TEXT);
        return label;
    }

    /** 文本框转小数，空字符串返回 null */
    private Double readDouble(String text) {
        if (text == null || text.trim().equals("")) {
            return null;
        }
        try {
            return Double.valueOf(text.trim());
        } catch (Exception e) {
            throw new RuntimeException("数量请填数字，不填就留空");
        }
    }
}
