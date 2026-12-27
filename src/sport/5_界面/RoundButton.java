package sport;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * 圆角按钮：背景自己画，比系统默认的方块按钮顺眼一点。
 * 鼠标移上去颜色变深一点，按下去再深一点，有反馈。
 * 用法不用记，界面里一律走 UiStyle.primaryButton / button / dangerButton。
 */
public class RoundButton extends JButton {

    private Color bgColor;      // 平时背景色
    private Color borderColor;  // 边框色

    public RoundButton(String text, Color bgColor, Color textColor, Color borderColor) {
        super(text);
        this.bgColor = bgColor;
        this.borderColor = borderColor;
        setFont(UiStyle.FONT_BODY);
        setForeground(textColor);
        setFocusPainted(false);        // 去掉点击后的一圈虚线
        setContentAreaFilled(false);   // 不画系统默认的方块底
        setBorderPainted(false);       // 不画系统默认的边框
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(6, 16, 6, 16));
    }

    /** 自己画圆角底和边框，然后把文字交给父类去画 */
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color paint = bgColor;
        if (getModel().isPressed()) {
            paint = darken(bgColor, 0.12);
        } else if (getModel().isRollover()) {
            paint = darken(bgColor, 0.05);
        }
        g2.setColor(paint);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.setColor(borderColor);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.dispose();

        super.paintComponent(g);
    }

    /** 把颜色压暗一点；白底的就改成极浅的灰，免得按下去看不出变化 */
    private Color darken(Color color, double rate) {
        if (color.equals(Color.WHITE)) {
            return new Color(243, 247, 250);
        }
        int r = (int) (color.getRed() * (1 - rate));
        int g = (int) (color.getGreen() * (1 - rate));
        int b = (int) (color.getBlue() * (1 - rate));
        return new Color(r, g, b);
    }
}
