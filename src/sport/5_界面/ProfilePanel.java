package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * 个人中心：查看和修改自己的资料、修改密码、看 BMI。
 */
public class ProfilePanel extends JPanel {

    private MainFrame owner;
    private UserService userService = new UserService();

    private JLabel usernameLabel = new JLabel();
    private JTextField nicknameField = new JTextField(12);
    private JComboBox<String> genderBox = new JComboBox<String>();
    private JTextField heightField = new JTextField(12);
    private JTextField weightField = new JTextField(12);
    private JTextField targetField = new JTextField(12);
    private JTextField phoneField = new JTextField(12);
    private JLabel bmiLabel = new JLabel();

    public ProfilePanel(MainFrame owner) {
        this.owner = owner;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 26, 16, 26));
        setBackground(UiStyle.BG);

        genderBox.addItem("男");
        genderBox.addItem("女");
        genderBox.addItem("保密");

        UiStyle.styleField(nicknameField);
        UiStyle.styleField(heightField);
        UiStyle.styleField(weightField);
        UiStyle.styleField(targetField);
        UiStyle.styleField(phoneField);

        // 表单：整块放进白卡片，像一张资料表
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UiStyle.CARD);

        int row = 0;
        addRow(formPanel, row++, "账号：", usernameLabel);
        addRow(formPanel, row++, "昵称：", nicknameField);
        addRow(formPanel, row++, "性别：", genderBox);
        addRow(formPanel, row++, "身高（厘米）：", heightField);
        addRow(formPanel, row++, "体重（公斤）：", weightField);
        addRow(formPanel, row++, "目标体重（公斤）：", targetField);
        addRow(formPanel, row++, "手机号：", phoneField);
        addRow(formPanel, row++, "BMI：", bmiLabel);

        JPanel card = UiStyle.card("我的资料");
        card.add(formPanel, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        // 底部按钮：保存是主按钮，注销用红字，提醒这是不可逆操作
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 12));
        buttonPanel.setBackground(UiStyle.BG);
        JButton saveButton = UiStyle.primaryButton("保存资料");
        JButton passwordButton = UiStyle.button("修改密码");
        JButton deleteAccountButton = UiStyle.dangerButton("注销账号");
        buttonPanel.add(saveButton);
        buttonPanel.add(passwordButton);
        buttonPanel.add(deleteAccountButton);
        add(buttonPanel, BorderLayout.SOUTH);

        saveButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                saveProfile();
            }
        });
        passwordButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                changePassword();
            }
        });
        deleteAccountButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                deleteAccount();
            }
        });
    }

    /** 往表单里加一行：左边是标题，右边是输入框 */
    private void addRow(JPanel panel, int row, String title, java.awt.Component input) {
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiStyle.FONT_BODY);
        titleLabel.setForeground(UiStyle.TEXT);

        GridBagConstraints c1 = new GridBagConstraints();
        c1.gridx = 0;
        c1.gridy = row;
        c1.anchor = GridBagConstraints.EAST;
        c1.insets = new Insets(7, 6, 7, 12);
        panel.add(titleLabel, c1);

        GridBagConstraints c2 = new GridBagConstraints();
        c2.gridx = 1;
        c2.gridy = row;
        c2.anchor = GridBagConstraints.WEST;
        c2.weightx = 1.0;   // 让输入框把多出来的宽度占掉，整块表单就靠左显示
        c2.insets = new Insets(7, 0, 7, 6);
        panel.add(input, c2);
    }

    /** 把用户对象里的值填到输入框里 */
    public void refreshData() {
        User user = owner.getUser();
        usernameLabel.setText(user.getUsername());
        nicknameField.setText(user.getNickname() == null ? "" : user.getNickname());
        genderBox.setSelectedItem(user.getGender() == null ? "保密" : user.getGender());
        heightField.setText(user.getHeight() == null ? "" : String.valueOf(user.getHeight()));
        weightField.setText(user.getWeight() == null ? "" : String.valueOf(user.getWeight()));
        targetField.setText(user.getTargetWeight() == null ? "" : String.valueOf(user.getTargetWeight()));
        phoneField.setText(user.getPhone() == null ? "" : user.getPhone());

        // BMI = 体重 ÷ 身高(米) 的平方
        if (user.getHeight() != null && user.getWeight() != null && user.getHeight() > 0) {
            double heightInMeter = user.getHeight() / 100;
            double bmi = user.getWeight() / (heightInMeter * heightInMeter);
            bmiLabel.setText(String.format("%.1f", bmi));
        } else {
            bmiLabel.setText("填了身高体重才能算");
        }
    }

    /** 保存资料 */
    private void saveProfile() {
        User user = owner.getUser();
        try {
            user.setNickname(nicknameField.getText());
            user.setGender((String) genderBox.getSelectedItem());
            user.setHeight(readDouble(heightField.getText(), "身高"));
            user.setWeight(readDouble(weightField.getText(), "体重"));
            user.setTargetWeight(readDouble(targetField.getText(), "目标体重"));
            user.setPhone(phoneField.getText());

            userService.updateProfile(user);
            owner.refreshAll();
            JOptionPane.showMessageDialog(this, "资料已保存");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 修改密码：弹出三个输入框 */
    private void changePassword() {
        JPasswordField oldField = new JPasswordField();
        JPasswordField newField = new JPasswordField();
        JPasswordField confirmField = new JPasswordField();

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 8));
        panel.add(new JLabel("旧密码："));
        panel.add(oldField);
        panel.add(new JLabel("新密码（至少 6 位）："));
        panel.add(newField);
        panel.add(new JLabel("确认新密码："));
        panel.add(confirmField);

        int result = JOptionPane.showConfirmDialog(this, panel, "修改密码",
                JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            userService.changePassword(owner.getUser(),
                    new String(oldField.getPassword()),
                    new String(newField.getPassword()),
                    new String(confirmField.getPassword()));
            JOptionPane.showMessageDialog(this, "密码修改成功");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * 注销账号：删除自己的全部数据。
     * 连点两次确认，第一次说明后果，第二次是“最后确认”，防手滑。
     * 删除动作本身在 UserService 里用事务做，这里只管问用户。
     */
    private void deleteAccount() {
        User user = owner.getUser();

        int first = JOptionPane.showConfirmDialog(this,
                "警告：注销后你的所有运动计划、打卡记录、体重记录都会被永久删除，无法恢复！\n"
              + "账号：" + user.getUsername() + "\n\n确定要继续吗？",
                "注销账号", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (first != JOptionPane.YES_OPTION) {
            return;
        }

        int second = JOptionPane.showConfirmDialog(this,
                "再确认一次：真的要把「" + user.getUsername() + "」的所有数据删掉吗？",
                "最后确认", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (second != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            userService.deleteAccount(user.getUserId());
            JOptionPane.showMessageDialog(this, "账号已注销，你的数据已经全部清除");
            owner.dispose();                       // 关掉主窗口
            new LoginFrame().setVisible(true);     // 回到登录界面
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 文本框转小数，空着返回 null */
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
