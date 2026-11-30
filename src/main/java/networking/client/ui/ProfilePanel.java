package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Profile tab for the logged-in user. */
public class ProfilePanel extends JPanel {

    public ProfilePanel(String username, String role) {
        super(new BorderLayout());

        JPanel header = new JPanel(new GridLayout(0, 1));
        header.setOpaque(false);
        header.add(Theme.label(username, true, 32));
        header.add(Theme.label(role, false, 18));

        JPanel card = Theme.card(new BorderLayout());
        card.add(header, BorderLayout.NORTH);
        card.add(new JLabel("Profile not set up yet.", SwingConstants.CENTER), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }
}
