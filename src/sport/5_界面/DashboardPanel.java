package sport;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import java.util.Calendar; 
import java.util.List;

/**
 * 首页：4 个数字卡片 + 减重目标进度条 + 最近 8 条打卡。
 */
public class DashboardPanel extends JPanel {

    private MainFrame owner;
    private ReportService reportService = new ReportService();
    private RecordService recordService = new RecordService();

    private JLabel todayLabel = new JLabel("0");
    private JLabel weekLabel = new JLabel("0");
    private JLabel monthLabel = new JLabel("0");
    private JLabel streakLabel = new JLabel("0");

    private JProgressBar goalBar = new JProgressBar(0, 100);  //创建一根,进度条
    private JLabel goalLabel = new JLabel();

    private DefaultTableModel recentModel;
    private JTable recentTable;

    public DashboardPanel(MainFrame owner) {
        this.owner = owner;
        setLayout(new BorderLayout(12, 12));	// 用“东南西北中”的布局，间距12像素
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));  // 四周留白，不贴屏幕边缘
        setBackground(UiStyle.BG);	//设置背景色

        // 上面 4 个数字卡片
        JPanel cardPanel = new JPanel(new GridLayout(1, 4, 12, 0));// 用 1行4列 的网格布局
        cardPanel.setBackground(UiStyle.BG);
        cardPanel.add(makeCard("今日运动分钟", todayLabel));     // 调用自定义的 makeCard 方法，把之前定义好的 4 个 JLabel 塞进去
        cardPanel.add(makeCard("近 7 天打卡次数", weekLabel));
        cardPanel.add(makeCard("本月消耗千卡", monthLabel));
        cardPanel.add(makeCard("连续打卡天数", streakLabel));
        // 放在最北边（顶部）
		add(cardPanel, BorderLayout.NORTH);

        // 中间分左右两块
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        centerPanel.setBackground(UiStyle.BG);

        // 左边：目标进度（白卡片 + 主色进度条）
        JPanel goalPanel = UiStyle.card("减重目标进度");
        JPanel goalBody = new JPanel(new BorderLayout(0, 15));
        goalBody.setBackground(UiStyle.CARD);
        goalBar.setStringPainted(true);
        goalBar.setForeground(UiStyle.PRIMARY);//进度条颜色
        goalBar.setBackground(new java.awt.Color(235, 240, 238));
        goalBody.add(goalBar, BorderLayout.NORTH);
        goalLabel.setHorizontalAlignment(JLabel.CENTER);
        goalLabel.setVerticalAlignment(JLabel.TOP);
        goalLabel.setFont(UiStyle.FONT_BODY);
        goalLabel.setForeground(UiStyle.MUTED);
        goalBody.add(goalLabel, BorderLayout.CENTER);
        goalPanel.add(goalBody, BorderLayout.CENTER);
        centerPanel.add(goalPanel);

        // 右边：最近打卡
        String[] columns = {"时间", "运动", "时长(分)", "消耗(千卡)"}; //定义一个字符串数组，作为表格的表头。
        recentModel = new DefaultTableModel(columns, 0); 
        recentTable = new JTable(recentModel);
        UiStyle.styleTable(recentTable);   // 表头配色、行高、选中色统一在这里

        JPanel recentPanel = UiStyle.card("最近打卡");
        recentPanel.add(UiStyle.scroll(recentTable), BorderLayout.CENTER);
        centerPanel.add(recentPanel);

        add(centerPanel, BorderLayout.CENTER);
    }

    /** 造一个“小标题 + 大数字”的卡片 */  //主要都是些美化工具
    private JPanel makeCard(String title, JLabel valueLabel) {
        JPanel panel = UiStyle.card(null);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiStyle.FONT_SMALL);
        titleLabel.setForeground(UiStyle.MUTED);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(2, 0, 6, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        valueLabel.setFont(UiStyle.FONT_NUMBER);
        valueLabel.setForeground(UiStyle.PRIMARY_DARK);
        valueLabel.setHorizontalAlignment(JLabel.CENTER);
        panel.add(valueLabel, BorderLayout.CENTER);
        return panel;
    }

    /** 从数据库重新取数据并显示 */
    public void refreshData() {
        User user = owner.getUser();
        int userId = user.getUserId();

        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1;

        double[] today = reportService.today(userId);
        double[] week = reportService.last7Days(userId);
        double[] monthStat = reportService.month(userId, year, month);

        todayLabel.setText(String.format("%.1f", today[1]));
        weekLabel.setText(String.valueOf((int) week[0]));
        monthLabel.setText(String.format("%.1f", monthStat[2]));
        streakLabel.setText(String.valueOf(reportService.streakDays(userId)));

        // 目标进度条
        int percent = reportService.goalPercent(user);
        if (percent < 0) {
            goalBar.setValue(0);
            goalBar.setString("未设置目标");
            goalLabel.setText("到“个人中心”填写目标体重，就能看到进度");
        } else {
            goalBar.setValue(percent);
            goalBar.setString(percent + "%");
            goalLabel.setText("当前体重 " + user.getWeight() + " 公斤　目标 "
                    + user.getTargetWeight() + " 公斤");
        }

        // 最近打卡列表
        recentModel.setRowCount(0);
        List<SportRecord> list = recordService.listRecent(userId);
        SimpleDateFormat format = new SimpleDateFormat("MM-dd HH:mm");
        for (int i = 0; i < list.size(); i++) {
            SportRecord record = list.get(i);
            recentModel.addRow(new Object[] {
                    format.format(record.getRecordTime()),
                    record.getTypeName(),
                    String.format("%.1f", record.getDurationMin()),
                    String.format("%.1f", record.getCalorie())
            });
        }
    }
}
