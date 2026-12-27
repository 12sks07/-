package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 主窗口：上面是欢迎栏，中间用选项卡装 5 个页面。
 * 用 JTabbedPane（选项卡）而不是自己做导航栏，代码少很多，也好理解。
 */
 
public class MainFrame extends JFrame {

    private User user;

    private DashboardPanel dashboardPanel;
    private RecordPanel recordPanel;
    private PlanPanel planPanel;
    private ReportPanel reportPanel;
    private ProfilePanel profilePanel;

    private JLabel welcomeLabel = new JLabel();

    public MainFrame(User user) {	//构造方法
        this.user = user;

        setTitle("个人运动打卡系统");
        setSize(1000, 680);
        setLocationRelativeTo(null); // 把窗口放在电脑屏幕正中间
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);// 点右上角X关闭时，彻底退出程序（防止后台偷偷运行）
        setLayout(new BorderLayout());	//设置布局为“东南西北中”的边界布局
        getContentPane().setBackground(UiStyle.BG);	// 设置背景色（用了自定义的美化工具类）

        // 顶部欢迎栏：主色底 + 白字，界面第一眼靠这里撑起来
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(UiStyle.PRIMARY);	 // 背景设为绿色
        topPanel.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
		// 2. 放欢迎文字
        welcomeLabel.setFont(new Font("微软雅黑", Font.BOLD, 17));
        welcomeLabel.setForeground(Color.WHITE);	// 白字
        topPanel.add(welcomeLabel, BorderLayout.WEST);	// 放在顶部面板的左边（WEST）

        // 退出按钮：绿底上放一个描边按钮，不抢主色的视觉
        JButton logoutButton = new JButton("退出登录");
        logoutButton.setFont(UiStyle.FONT_BODY);
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setBackground(UiStyle.PRIMARY_DARK);
        logoutButton.setFocusPainted(false);
        logoutButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 90), 1),
                BorderFactory.createEmptyBorder(5, 14, 5, 14)));
        topPanel.add(logoutButton, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);	// 4. 把整个顶部面板，焊在主窗口的北边（NORTH，也就是最上面）

        // 中间 5 个页面
        dashboardPanel = new DashboardPanel(this);//构造方法初始化 
        recordPanel = new RecordPanel(this);
        planPanel = new PlanPanel(this);
        reportPanel = new ReportPanel(this);
        profilePanel = new ProfilePanel(this);
		// 2. 造一个标签页容器（JTabbedPane）
        JTabbedPane tabbedPane = new JTabbedPane();
        UiStyle.styleTabs(tabbedPane);                       // 页签换成扁平样式
        tabbedPane.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        tabbedPane.add("首页", dashboardPanel);
        tabbedPane.add("打卡记录", recordPanel);
        tabbedPane.add("运动计划", planPanel);
        tabbedPane.add("数据统计", reportPanel);
        tabbedPane.add("个人中心", profilePanel);
		// 3. 把整个标签页容器，放在主窗口的正中间（CENTER）
        add(tabbedPane, BorderLayout.CENTER);

/*事件*/ logoutButton.addActionListener(new ActionListener() {   //事件
            public void actionPerformed(ActionEvent e) {
                dispose();	// 销毁当前的 MainFrame 主窗口
                new LoginFrame().setVisible(true);
            }
        });

        updateHeader();	 // 把 "欢迎，张三（demo）" 这行字填到左上角
        refreshAll();	// 核心大招：命令下面 5 个面板，立刻去数据库查数据，把表格和数字填满	
    }

    /** 当前登录的用户，各个页面都要用到 */
    public User getUser() {
        return user;
    }

    /** 刷新顶部欢迎文字 */
    public void updateHeader() {
        String nickname = user.getNickname();
        if (nickname == null || nickname.equals("")) {
            nickname = user.getUsername();
        }
        welcomeLabel.setText("欢迎，" + nickname + "（" + user.getUsername() + "）");
    }

    /** 刷新所有页面（改了数据以后调用） */
    public void refreshAll() {
        dashboardPanel.refreshData();
        recordPanel.refreshData();
        planPanel.refreshData();
        reportPanel.refreshData();
        profilePanel.refreshData();
        updateHeader();
    }
}
