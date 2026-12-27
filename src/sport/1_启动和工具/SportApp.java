package sport;

import javax.swing.JOptionPane;
import javax.swing.UIManager;
import java.awt.Font;
import java.sql.Connection;

/**
 * 程序入口：设置字体 -> 检查数据库 -> 打开登录窗口。
 * 只需要运行这个类的 main 方法。
 */
public class SportApp {

    public static void main(String[] args) {
        // 统一设置界面字体，避免中文显示成方块
        Font font = new Font("微软雅黑", Font.PLAIN, 14);
        UIManager.put("Label.font", font);
        UIManager.put("Button.font", font);
        UIManager.put("TextField.font", font);
        UIManager.put("PasswordField.font", font);
        UIManager.put("ComboBox.font", font);
        UIManager.put("Table.font", font);
        UIManager.put("TableHeader.font", font);
        UIManager.put("TabbedPane.font", font);
        UIManager.put("OptionPane.messageFont", font);
        UIManager.put("OptionPane.buttonFont", font);

        // 先试一下数据库能不能连上，连不上就直接提示，免得后面一堆报错看不懂
        try {
            Connection conn = DBUtil.getConnection();
            conn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "连接数据库失败：" + e.getMessage()
                    + "\n\n请检查：\n1. SQL Server 服务有没有启动\n2. DBUtil 里的账号密码对不对"
                    + "\n3. 有没有把 lib 目录下的驱动 jar 加到工程里");
            return;
        }

        new LoginFrame().setVisible(true);
    }
}
