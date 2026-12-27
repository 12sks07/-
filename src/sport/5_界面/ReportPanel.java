package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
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
	数据统计页面：本月汇总 + 运动类型分布（调存储过程）+ 体重记录与目标进度。
 **/
public class ReportPanel extends JPanel {

    private MainFrame owner;
    private ReportService reportService = new ReportService();

    private JComboBox<String> yearBox = new JComboBox<String>();
    private JComboBox<String> monthBox = new JComboBox<String>();
    private JLabel summaryLabel = new JLabel("还没有数据");

    private DefaultTableModel typeModel;
    private DefaultTableModel weightModel;
    private JTable weightTable;
    private JProgressBar goalBar = new JProgressBar(0, 100);
    private JLabel goalLabel = new JLabel();

    private List<WeightLog> weightList = new ArrayList<WeightLog>();

    public ReportPanel(MainFrame owner) {
        this.owner = owner;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UiStyle.BG);

        // ---------- 顶部查询条 ----------
        JPanel topPanel = UiStyle.bar();
        int thisYear = Calendar.getInstance().get(Calendar.YEAR);
        yearBox.addItem(String.valueOf(thisYear - 1));
        yearBox.addItem(String.valueOf(thisYear));
        yearBox.setSelectedItem(String.valueOf(thisYear));
        for (int i = 1; i <= 12; i++) {
            monthBox.addItem(String.valueOf(i));
        }
        monthBox.setSelectedItem(String.valueOf(Calendar.getInstance().get(Calendar.MONTH) + 1));

        JButton queryButton = UiStyle.primaryButton("查询");
        topPanel.add(formLabel("年份："));
        topPanel.add(yearBox);
        topPanel.add(formLabel("月份："));
        topPanel.add(monthBox);
        topPanel.add(queryButton);

        summaryLabel.setFont(UiStyle.FONT_BODY);
        summaryLabel.setForeground(UiStyle.MUTED);
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        topPanel.add(summaryLabel);
        add(topPanel, BorderLayout.NORTH);

        queryButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                loadData();
            }
        });

        // ---------- 中间左右两块 ----------
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        centerPanel.setBackground(UiStyle.BG);

        // 左边：运动类型分布
        String[] typeColumns = {"运动", "次数", "总分钟", "总千卡"};
        typeModel = new DefaultTableModel(typeColumns, 0);
        JTable typeTable = new JTable(typeModel);
        UiStyle.styleTable(typeTable);

        JPanel typePanel = UiStyle.card("本月运动类型分布（存储过程统计）");
        typePanel.add(UiStyle.scroll(typeTable), BorderLayout.CENTER);
        centerPanel.add(typePanel);

        // 右边：体重记录 + 目标进度
        String[] weightColumns = {"日期", "体重(公斤)", "备注"};
        weightModel = new DefaultTableModel(weightColumns, 0);
        weightTable = new JTable(weightModel);
        UiStyle.styleTable(weightTable);

        JPanel weightPanel = UiStyle.card("体重记录与目标");
        JPanel weightBody = new JPanel(new BorderLayout(0, 10));
        weightBody.setBackground(UiStyle.CARD);
        weightBody.add(UiStyle.scroll(weightTable), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 8));
        bottomPanel.setBackground(UiStyle.CARD);
        goalBar.setStringPainted(true);
        goalBar.setForeground(UiStyle.PRIMARY);
        goalBar.setBackground(new java.awt.Color(235, 240, 238));
        bottomPanel.add(goalBar, BorderLayout.NORTH);

        goalLabel.setHorizontalAlignment(JLabel.CENTER);
        goalLabel.setFont(UiStyle.FONT_BODY);
        goalLabel.setForeground(UiStyle.MUTED);
        bottomPanel.add(goalLabel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        buttonPanel.setBackground(UiStyle.CARD);
        JButton addWeightButton = UiStyle.primaryButton("记录体重");
        JButton deleteWeightButton = UiStyle.dangerButton("删除记录");
        buttonPanel.add(addWeightButton);
        buttonPanel.add(deleteWeightButton);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);

        weightBody.add(bottomPanel, BorderLayout.SOUTH);
        weightPanel.add(weightBody, BorderLayout.CENTER);
        centerPanel.add(weightPanel);

        add(centerPanel, BorderLayout.CENTER);

        addWeightButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                addWeight();
            }
        });
        deleteWeightButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                deleteWeight();
            }
        });
    }

    /** 主界面刷新时调用 */
    public void refreshData() {
        loadData();
    }

    /** 查本月汇总、类型分布、体重列表 */
    private void loadData() {
        User user = owner.getUser();
        int userId = user.getUserId();
        int year = Integer.parseInt((String) yearBox.getSelectedItem());
        int month = Integer.parseInt((String) monthBox.getSelectedItem());

        // 本月汇总
        double[] monthStat = reportService.month(userId, year, month);
        summaryLabel.setText("本月打卡 " + (int) monthStat[0] + " 次，共 "
                + String.format("%.1f", monthStat[1]) + " 分钟，消耗 "
                + String.format("%.1f", monthStat[2]) + " 千卡");

        // 类型分布（存储过程）
        typeModel.setRowCount(0);
        Object[][] typeData = reportService.typeStat(userId, year, month);
        for (int i = 0; i < typeData.length; i++) {
            typeModel.addRow(typeData[i]);
        }
        if (typeData.length == 0) {
            typeModel.addRow(new Object[] {"本月还没有打卡", "-", "-", "-"});
        }

        // 体重记录
        weightModel.setRowCount(0);
        weightList = reportService.weightList(userId);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        for (int i = 0; i < weightList.size(); i++) {
            WeightLog log = weightList.get(i);
            String remark = log.getRemark() == null ? "" : log.getRemark();
            weightModel.addRow(new Object[] {
                    format.format(log.getLogDate()),
                    String.format("%.1f", log.getWeight()),
                    remark
            });
        }

        // 目标进度
        int percent = reportService.goalPercent(user);
        if (percent < 0) {
            goalBar.setValue(0);
            goalBar.setString("未设置目标");
            goalLabel.setText("到“个人中心”填写目标体重");
        } else {
            goalBar.setValue(percent);
            goalBar.setString(percent + "%");
            goalLabel.setText("当前 " + user.getWeight() + " 公斤，目标 " + user.getTargetWeight() + " 公斤");
        }
    }

    /** 工具栏上的小标题，统一字体和颜色 */
    private JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyle.FONT_BODY);
        label.setForeground(UiStyle.TEXT);
        return label;
    }

    /** 弹出小表单记录体重 */
    private void addWeight() {
        JTextField weightField = new JTextField();
        JTextField dateField = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        JTextField remarkField = new JTextField();

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 5, 8));
        formPanel.add(new JLabel("体重（公斤）："));
        formPanel.add(weightField);
        formPanel.add(new JLabel("日期（yyyy-MM-dd）："));
        formPanel.add(dateField);
        formPanel.add(new JLabel("备注："));
        formPanel.add(remarkField);

        int result = JOptionPane.showConfirmDialog(this, formPanel, "记录体重",
                JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            double weight = Double.parseDouble(weightField.getText().trim());
            Date logDate = new SimpleDateFormat("yyyy-MM-dd").parse(dateField.getText().trim());
            reportService.addWeight(owner.getUser(), weight, logDate, remarkField.getText());
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 删除选中的体重记录 */
    private void deleteWeight() {
        int row = weightTable.getSelectedRow();
        if (row < 0 || row >= weightList.size()) {
            JOptionPane.showMessageDialog(this, "请先在表格里选中一行");
            return;
        }
        WeightLog log = weightList.get(row);
        int answer = JOptionPane.showConfirmDialog(this, "确定删除这条体重记录吗？", "确认",
                JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            reportService.deleteWeight(log.getLogId());
            owner.refreshAll();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }
}
