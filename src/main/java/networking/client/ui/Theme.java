package networking.client.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.LayoutManager;
import java.io.InputStream;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Colors, fonts and components. */
public class Theme {

    public static final Color BROWN = new Color(0xC8AD9B);
    public static final Color TAN = new Color(0xEADBD0);
    public static final Color WHITE = new Color(0xFBF9F7);
    public static final Color BLACK = new Color(0x141414);

    private static Font regular = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    private static Font bold = new Font(Font.SANS_SERIF, Font.BOLD, 14);

    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            regular = loadFont("SpaceGrotesk-Regular.ttf");
            bold = loadFont("SpaceGrotesk-Bold.ttf");
        } catch (Exception e) {
            System.err.println("Using default look and fonts: " + e.getMessage());
        }

        String[] fontKeys = {"Label.font", "Button.font", "TextField.font",
                "PasswordField.font", "ComboBox.font", "CheckBox.font"};
        for (String key : fontKeys) {
            UIManager.put(key, font(false, 15));
        }
        UIManager.put("Panel.background", BROWN);
        UIManager.put("CheckBox.background", WHITE);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.buttonBackground", WHITE);
        UIManager.put("Label.foreground", BLACK);
        UIManager.put("Button.gradient", null);
        UIManager.put("CheckBox.gradient", null);
        UIManager.put("TextField.border", outline(6));
        UIManager.put("PasswordField.border", outline(6));
    }

    public static Font font(boolean isBold, float size) {
        return (isBold ? bold : regular).deriveFont(size);
    }

    public static JLabel label(String text, boolean isBold, float size) {
        JLabel label = new JLabel(text);
        label.setFont(font(isBold, size));
        return label;
    }

    public static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(font(true, 16));
        button.setBackground(WHITE);
        button.setFocusPainted(false);
        button.setBorder(outline(10));
        return button;
    }

    /** A white panel with a thin black border. */
    public static JPanel card(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(WHITE);
        card.setBorder(outline(20));
        return card;
    }

    /** A thin black line with blank space inside it. */
    public static Border outline(int padding) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BLACK),
                BorderFactory.createEmptyBorder(padding, padding + 8, padding, padding + 8));
    }

    private static Font loadFont(String file) throws Exception {
        try (InputStream in = Theme.class.getResourceAsStream("/fonts/" + file)) {
            Font font = Font.createFont(Font.TRUETYPE_FONT, in);
            // Registering lets HTML labels find the font by name too.
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        }
    }
}
