package gobeyond.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Small set of shared Swing styles. */
final class View {
    static final Color NAVY = new Color(19, 43, 66);
    static final Color TEAL = new Color(0, 106, 98);
    static final Color PALE = new Color(235, 243, 246);
    static final Color MUTED = new Color(69, 92, 112);

    private View() { }

    static JPanel panel(LayoutManager layout, Color color, int v, int h) {
        JPanel p = new JPanel(layout);
        p.setBackground(color);
        p.setBorder(new EmptyBorder(v, h, v, h));
        return p;
    }

    static JLabel label(String s, int size, Color color) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("SansSerif", Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    static JButton button(String text, Color bg, Runnable action) {
        JButton b = new JButton(text);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBackground(bg);
        b.setForeground(bg.equals(PALE) || bg.equals(Color.WHITE) ? NAVY : Color.WHITE);
        b.setBorder(new EmptyBorder(9, 14, 9, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        b.addChangeListener(e -> b.setBackground(b.getModel().isPressed() ? bg.darker()
            : b.getModel().isRollover() ? (bg.equals(PALE) ? new Color(208,229,235) : bg.brighter()) : bg));
        return b;
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Check details", JOptionPane.WARNING_MESSAGE);
    }

    static JTextArea details() {
        JTextArea area = new JTextArea(4, 34);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setForeground(NAVY);
        area.setFont(new Font("SansSerif", Font.PLAIN, 15));
        return area;
    }
}
