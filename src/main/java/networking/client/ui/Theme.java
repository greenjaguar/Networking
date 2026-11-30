// Theme.java - Shared colors and a few small layout helpers used by every screen.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.LayoutManager;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.UIManager;

public class Theme {

    public static final Color BROWN = new Color(0xC8AD9B);
    public static final Color WHITE = new Color(0xFBF9F7);

    public static void install() {
        UIManager.put("Panel.background", BROWN);
    }

    // White panel with a thin black border
    public static JPanel card(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK), BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        return card;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        return label;
    }

    public static JPanel row(Component... parts) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.setOpaque(false);
        for (Component part : parts) {
            row.add(part);
        }
        return row;
    }

    // Putting the list at the top stops short lists from stretching to fill the space
    public static JScrollPane scroll(JPanel list) {
        JPanel top = new JPanel(new BorderLayout());
        top.add(list, BorderLayout.NORTH);
        return new JScrollPane(top);
    }
}
