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
import java.util.Date;
import java.util.List;

/**
 * 运动计划页面：新建、修改、改状态、删除计划。
 * 表格里的“已完成次数”来自视图 v_plan_progress。
 */
public class PlanPanel extends JPanel {

    private MainFrame owner;
    private PlanService planService = new PlanService();
    private SportTypeDao typeDao = new SportTypeDao();

    private DefaultTableModel tableModel;
    private JTable table;
    private List<SportPlan> currentList = new ArrayList<SportPlan>();

    public PlanPanel(MainFrame owner) {
        this.owner = owner;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UiStyle.BG);

        // 顶部按钮：白条 + 统一按钮，主按钮留给“新建计划”
        JPanel toolBar = UiStyle.bar();
        JButton addButton = UiStyle.primaryButton("新建计划");
        JButton editButton = UiStyle.button("修改");
        JButton finishButton = UiStyle.button("标记已完成");
        JButton giveUpButton = UiStyle.button("标记已放弃");
        JButton deleteButton = UiStyle.dangerButton("删除");
        toolBar.add(addButton);
        toolBar.add(editButton);
        toolBar.add(finishButton);
        toolBar.add(giveUpButton);
        toolBar.add(deleteButton);
        add(toolBar, BorderLayout.NORTH);

        // 表格
        String[] columns = {"编号", "计划名称", "运动", "目标次数", "已完成", "完成率", "开始日期", "结束日期", "状态"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        UiStyle.styleTable(table);
        add(UiStyle.scroll(table), BorderLayout.CENTER);

        addButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                showForm(null);
            }
        });
        editButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                SportPlan plan = getSelectedPlan();
                if (plan != null) {
                    showForm(plan);
                }
            }
        });
        finishButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                changeStatus("已完成");
            }
        });
        giveUpButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                changeStatus("已放弃");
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
        int userId = owner.getUser().getUserId();

        // 先把该结算的计划结算掉，再查列表：
        // 打够次数 → 已完成；过了结束日期还没打够 → 已放弃。
        // 放在查询前面，界面才不会先显示旧状态再跳一下。
        // 结算失败不影响显示，所以只记录不往外抛。
        try {
            planService.settlePlans(userId);
        } catch (Exception ex) {
            System.err.println("结算计划状态失败：" + ex.getMessage());
        }

        currentList = planService.listByUser(userId);
        tableModel.setRowCount(0);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");

        for (int i = 0; i < currentList.size(); i++) {
            SportPlan plan = currentList.get(i);
            String typeName = plan.getTypeName() == null ? "不限" : plan.getTypeName();
            tableModel.addRow(new Object[] {
                    String.valueOf(plan.getPlanId()),
                    plan.getPlanName(),
                    typeName,
                    String.valueOf(plan.getTargetTimes()),
                    String.valueOf(plan.getDoneTimes()),
                    plan.getPercent() + "%",
                    format.format(plan.getStartDate()),
                    format.format(plan.getEndDate()),
                    plan.getStatus()
            });
        }
    }

    private SportPlan getSelectedPlan() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            JOptionPane.showMessageDialog(this, "请先在表格里选中一行");
            return null;
        }
        return currentList.get(row);
    }

    /** 新增/修改共用表单，oldPlan 为 null 表示新建 */
    private void showForm(SportPlan oldPlan) {
        List<SportType> typeList = typeDao.findAll();
        JComboBox<String> typeBox = new JComboBox<String>();
        typeBox.addItem("综合计划（不限运动）");
        for (int i = 0; i < typeList.size(); i++) {
            typeBox.addItem(typeList.get(i).getTypeName());
        }

        JTextField nameField = new JTextField();
        JTextField targetField = new JTextField("8");
        JTextField startField = new JTextField();
        JTextField endField = new JTextField();
        JTextField remarkField = new JTextField();

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        Date today = new Date();
        startField.setText(format.format(today));
        endField.setText(format.format(new Date(today.getTime() + 30L * 24 * 60 * 60 * 1000)));

        if (oldPlan != null) {
            nameField.setText(oldPlan.getPlanName());
            targetField.setText(String.valueOf(oldPlan.getTargetTimes()));
            startField.setText(format.format(oldPlan.getStartDate()));
            endField.setText(format.format(oldPlan.getEndDate()));
            if (oldPlan.getRemark() != null) {
                remarkField.setText(oldPlan.getRemark());
            }
            if (oldPlan.getTypeId() != null) {
                for (int i = 0; i < typeList.size(); i++) {
                    if (typeList.get(i).getTypeId() == oldPlan.getTypeId()) {
                        typeBox.setSelectedIndex(i + 1);
                    }
                }
            }
        }

        JPanel formPanel = new JPanel(new GridLayout(6, 2, 5, 8));
        formPanel.add(new JLabel("计划名称："));
        formPanel.add(nameField);
        formPanel.add(new JLabel("运动类型："));
        formPanel.add(typeBox);
        formPanel.add(new JLabel("目标次数："));
        formPanel.add(targetField);
        formPanel.add(new JLabel("开始日期（yyyy-MM-dd）："));
        formPanel.add(startField);
        formPanel.add(new JLabel("结束日期（yyyy-MM-dd）："));
        formPanel.add(endField);
        formPanel.add(new JLabel("备注："));
        formPanel.add(remarkField);

        String title = oldPlan == null ? "新建计划" : "修改计划";
        int result = JOptionPane.showConfirmDialog(this, formPanel, title, JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String planName = nameField.getText();
            int targetTimes = Integer.parseInt(targetField.getText().trim());
            Date startDate = format.parse(startField.getText().trim());
            Date endDate = format.parse(endField.getText().trim());

            int typeIndex = typeBox.getSelectedIndex();
            Integer typeId = null;
            if (typeIndex > 0) {
                typeId = typeList.get(typeIndex - 1).getTypeId();
            }

            int userId = owner.getUser().getUserId();
            if (oldPlan == null) {
                planService.createPlan(userId, planName, typeId, targetTimes, startDate, endDate,
                        remarkField.getText());
                JOptionPane.showMessageDialog(this, "计划创建成功");
            } else {
                planService.updatePlan(oldPlan, planName, typeId, targetTimes, startDate, endDate,
                        remarkField.getText());
                JOptionPane.showMessageDialog(this, "计划修改成功");
            }
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 标记完成 / 放弃 */
    private void changeStatus(String status) {
        SportPlan plan = getSelectedPlan();
        if (plan == null) {
            return;
        }
        try {
            planService.updateStatus(plan.getPlanId(), status);
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 删除计划 */
    private void deleteSelected() {
        SportPlan plan = getSelectedPlan();
        if (plan == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "确定要删除这个计划吗？", "确认",
                JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            planService.deletePlan(plan.getPlanId());
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }
}
