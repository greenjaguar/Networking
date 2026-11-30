// NetworkingApp.java - Starts the desktop client and opens the main window.
package networking.client;

import javax.swing.SwingUtilities;

import networking.client.ui.MainFrame;
import networking.client.ui.Theme;

public class NetworkingApp {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Networking");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
