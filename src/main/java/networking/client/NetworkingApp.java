package networking.client;

import javax.swing.SwingUtilities;

import networking.client.ui.MainFrame;
import networking.client.ui.Theme;

/** Starting point for the Networking desktop client. */
public class NetworkingApp {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Networking");
        // Font formatting
        System.setProperty("awt.useSystemAAFontSettings", "on");

        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
