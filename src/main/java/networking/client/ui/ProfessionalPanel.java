package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Professional first tab: Available Now and scheduled meeting slots. */
public class ProfessionalPanel extends JPanel {

    public ProfessionalPanel() {
        super(new BorderLayout(20, 0));

        JPanel availableNow = Theme.card(new GridLayout(0, 1, 0, 8));
        availableNow.add(Theme.label("Available Now", true, 18));
        JCheckBox toggle = new JCheckBox("I can meet in the next 30 minutes");
        toggle.setEnabled(false); // needs the server
        availableNow.add(toggle);

        JPanel slots = Theme.card(new BorderLayout());
        slots.add(Theme.label("Scheduled Slots", true, 22), BorderLayout.NORTH);
        slots.add(new JLabel("No slots published yet.", SwingConstants.CENTER), BorderLayout.CENTER);

        JPanel left = new JPanel(new BorderLayout());
        left.add(availableNow, BorderLayout.NORTH);
        add(left, BorderLayout.WEST);
        add(slots, BorderLayout.CENTER);
    }
}
