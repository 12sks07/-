package sport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * 界面统一的“皮肤”：
 * 颜色、字体、按钮、卡片、表格全从这里取，以后想换配色只改这一个文件，所有页面跟着变。
 * 这个类只放静态常量和方法，不存任何数据，所以不需要 new。
 */
public class UiStyle {

    /** 主色：运动主题的绿，用在标题栏、主按钮、数字上 */
    public static final Color PRIMARY = new Color(47, 158, 110);
    public static final Color PRIMARY_DARK = new Color(30, 110, 76);
    public static final Color PRIMARY_LIGHT = new Color(232, 246, 240);

    /** 页面底色、卡片底色、文字色 */
    public static final Color BG = new Color(242, 245, 247);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(43, 52, 64);
    public static final Color MUTED = new Color(122, 135, 148);
    public static final Color BORDER = new Color(220, 227, 232);
    public static final Color DANGER = new Color(203, 76, 72);

    /** 表格用色 */
    public static final Color TABLE_HEADER = new Color(237, 244, 241);
    public static final Color TABLE_LINE = new Color(232, 237, 240);
    public static final Color SELECTED = new Color(226, 243, 235);

    /** 字体统一用微软雅黑，中文看起来比默认宋体整齐 */
    public static final Font FONT_TITLE = new Font("微软雅黑", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("微软雅黑", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("微软雅黑", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("微软雅黑", Font.PLAIN, 12);
    public static final Font FONT_NUMBER = new Font("微软雅黑", Font.BOLD, 26);

    /** 主按钮：绿底白字，一个页面只放一个，用来强调主要动作 */
    public static JButton primaryButton(String text) {
        return new RoundButton(text, PRIMARY, Color.WHITE, PRIMARY);
    }

    /** 普通按钮：白底深字 */
    public static JButton button(String text) {
        return new RoundButton(text, Color.WHITE, TEXT, BORDER);
    }

    /** 危险按钮：白底红字，用在删除、注销这种不可逆的操作上 */
    public static JButton dangerButton(String text) {
        return new RoundButton(text, Color.WHITE, DANGER, new Color(230, 190, 188));
    }

    /**
     * 造一张白卡片：细边框 + 内边距，标题可选（传 null 就不要标题）。
     * 卡片内部默认用 BorderLayout，往里 add 的时候记得指位置。
     */
    public static JPanel card(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(12, 14, 12, 14)));
        if (title != null) {
            JLabel label = new JLabel(title);
            label.setFont(FONT_SUBTITLE);
            label.setForeground(TEXT);
            label.setBorder(new EmptyBorder(0, 0, 10, 0));
            panel.add(label, BorderLayout.NORTH);
        }
        return panel;
    }

    /** 只给卡片套一层白底和边框，不设内边距（工具栏用） */
    public static JPanel bar() {
        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 7));
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(2, 8, 2, 8)));
        return panel;
    }

    /** 表格统一外观：表头配色、行高、去掉竖线、选中色 */
    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(FONT_BODY);
        table.setForeground(TEXT);
        table.setGridColor(TABLE_LINE);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(TEXT);
        table.setDefaultEditor(Object.class, null);   // 表格只读

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SUBTITLE);
        header.setBackground(TABLE_HEADER);
        header.setForeground(PRIMARY_DARK);
        header.setPreferredSize(new Dimension(10, 34));
        header.setReorderingAllowed(false);
    }

    /** 输入框统一外观：细边框 + 内边距 */
    public static void styleField(JComponent field) {
        field.setFont(FONT_BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(4, 8, 4, 8)));
    }

    /** 滚动面板：边框跟卡片一致，滚轮滚得快一点 */
    public static JScrollPane scroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scroll.getViewport().setBackground(CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** 一行说明文字的样式（灰色小字） */
    public static JLabel note(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL);
        label.setForeground(MUTED);
        return label;
    }

    /** 页签统一外观：去掉 Windows 默认的立体灰按钮感，选中的页签是白底加一条主色 */
    public static void styleTabs(JTabbedPane tabs) {
        tabs.setUI(new FlatTabbedPaneUI());
        tabs.setOpaque(false);
        tabs.setBackground(BG);
        tabs.setBorder(BorderFactory.createEmptyBorder());
        tabs.setFont(FONT_SUBTITLE);
    }

    /**
     * 自绘的页签外观。
     * 默认的 BasicTabbedPaneUI 会画一圈立体边框，看起来很土，
     * 这里把边框全去掉，只保留“选中页签白底 + 顶部一条主色线”。
     */
    private static class FlatTabbedPaneUI extends BasicTabbedPaneUI {

        private static final int TAB_HEIGHT = 38;

        @Override
        /** 页签高度 */
        protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight) {
            return TAB_HEIGHT;
        }

        @Override
        /** 页签宽度：在默认宽度基础上多一点左右留白 */
        protected int calculateTabWidth(int tabPlacement, int tabIndex, FontMetrics metrics) {
            return super.calculateTabWidth(tabPlacement, tabIndex, metrics) + 22;
        }

        @Override
        /** 边框不画，只靠底色区分 */
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
            // 什么都不画
        }

        @Override
        /** 页签底色：选中的是白底加一条主色，没选中的跟页面底色一样 */
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected) {
                g2.setColor(CARD);
                g2.fillRect(x, y, w, h);
                g2.setColor(PRIMARY);
                g2.fillRoundRect(x + 8, y + 2, w - 16, 4, 4, 4);
            } else {
                g2.setColor(BG);
                g2.fillRect(x, y, w, h);
            }
            g2.dispose();
        }

        @Override
        /** 页签文字：选中的用深色，没选中的淡一点 */
        protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                 int tabIndex, String title, Rectangle textRect, boolean isSelected) {
            g.setFont(font);
            g.setColor(isSelected ? TEXT : MUTED);
            g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
        }

        @Override
        /** 内容区外面的边框不画，各个页面自己已经有底色和留白 */
        protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            // 什么都不画
        }
    }
}
