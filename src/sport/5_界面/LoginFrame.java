package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 登录窗口：输入账号密码，登录成功就打开主界面。
 * 注册也放在这里，点“注册”按钮会弹出一个小表单。
 */
public class LoginFrame extends JFrame {

    private JTextField usernameField = new JTextField(12);
    private JPasswordField passwordField = new JPasswordField(12);
    private UserService userService = new UserService();

    public LoginFrame() {
        setTitle("个人运动打卡系统 - 登录");
        setSize(450, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiStyle.BG);

        UiStyle.styleField(usernameField);
        UiStyle.styleField(passwordField);

        // 顶部主色标题条：登录页的第一印象
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(UiStyle.PRIMARY);
        titlePanel.setBorder(BorderFactory.createEmptyBorder(28, 0, 24, 0));

        JLabel titleLabel = new JLabel("个人运动打卡系统", JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        titlePanel.add(titleLabel, BorderLayout.CENTER);

        JLabel subtitleLabel = new JLabel("记录每一次运动", JLabel.CENTER);
        subtitleLabel.setFont(UiStyle.FONT_SMALL);
        subtitleLabel.setForeground(new Color(255, 255, 255, 170));
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);
        add(titlePanel, BorderLayout.NORTH);

        // 中间输入区：套一张白卡片，左右留白
        JPanel formPanel = new JPanel(new GridLayout(3, 2, 12, 16));
        formPanel.setBackground(UiStyle.CARD);
        formPanel.add(formLabel("账号："));
        formPanel.add(usernameField);
        formPanel.add(formLabel("密码："));
        formPanel.add(passwordField);
        formPanel.add(formLabel("演示账号："));
        formPanel.add(UiStyle.note("demo / 123456"));

        JPanel card = UiStyle.card(null);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER, 1),
                BorderFactory.createEmptyBorder(24, 34, 24, 34)));
        card.add(formPanel, BorderLayout.CENTER);

        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setBackground(UiStyle.BG);
        centerWrap.setBorder(BorderFactory.createEmptyBorder(24, 45, 10, 45));
        centerWrap.add(card, BorderLayout.CENTER);
        add(centerWrap, BorderLayout.CENTER);

        // 底部按钮
        JPanel buttonPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 12, 0));
        buttonPanel.setBackground(UiStyle.BG);
        JButton loginButton = UiStyle.primaryButton("登录");
        JButton registerButton = UiStyle.button("注册新账号");
        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));
        add(buttonPanel, BorderLayout.SOUTH);

        loginButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doLogin();
            }
        });
        registerButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doRegister();
            }
        });

        // 回车等于点登录
        getRootPane().setDefaultButton(loginButton);
    }

    /** 点登录按钮后执行 */
    private void doLogin() {
        try {
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());
            User user = userService.login(username, password);

            // 登录成功，关掉登录窗口，打开主窗口
            dispose();
            new MainFrame(user).setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 点注册按钮后执行：弹出一个小表单填资料 */
    private void doRegister() {
        JTextField nameField = new JTextField();
        JPasswordField passwordField2 = new JPasswordField();
        JPasswordField confirmField = new JPasswordField();
        JTextField nicknameField = new JTextField();
        JComboBox<String> genderBox = new JComboBox<String>();
        genderBox.addItem("男");
        genderBox.addItem("女");
        genderBox.addItem("保密");
        JTextField heightField = new JTextField();
        JTextField weightField = new JTextField();
        JTextField targetField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(8, 2, 5, 5));
        panel.add(new JLabel("账号（至少 3 位）："));
        panel.add(nameField);
        panel.add(new JLabel("密码（至少 6 位）："));
        panel.add(passwordField2);
        panel.add(new JLabel("确认密码："));
        panel.add(confirmField);
        panel.add(new JLabel("昵称："));
        panel.add(nicknameField);
        panel.add(new JLabel("性别："));
        panel.add(genderBox);
        panel.add(new JLabel("身高（厘米，可不填）："));
        panel.add(heightField);
        panel.add(new JLabel("体重（公斤，可不填）："));
        panel.add(weightField);
        panel.add(new JLabel("目标体重（可不填）："));
        panel.add(targetField);

        int result = JOptionPane.showConfirmDialog(this, panel, "注册新账号",
                JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            User user = userService.register(
                    nameField.getText(),
                    new String(passwordField2.getPassword()),
                    new String(confirmField.getPassword()),
                    nicknameField.getText(),
                    (String) genderBox.getSelectedItem(),
                    readDouble(heightField.getText(), "身高"),
                    readDouble(weightField.getText(), "体重"),
                    readDouble(targetField.getText(), "目标体重"));

            JOptionPane.showMessageDialog(this, "注册成功，可以直接用新账号登录");
            usernameField.setText(user.getUsername());
            passwordField.setText("");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 表单左边的标题文字，统一字体和颜色 */
    private JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyle.FONT_BODY);
        label.setForeground(UiStyle.TEXT);
        return label;
    }

    /**
     * 把文本框里的文字转成小数。
     * 没填就返回 null（表示“不填”），填了不是数字就提示。
     */
    private Double readDouble(String text, String fieldName) {
        if (text == null || text.trim().equals("")) {
            return null;
        }
        try {
            return Double.valueOf(text.trim());
        } catch (Exception e) {
            throw new RuntimeException(fieldName + "请填数字");
        }
    }
}
