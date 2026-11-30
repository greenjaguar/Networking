package networking.client.ui;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Meetings tab, shared by students and professionals. */
public class MeetingsPanel extends JPanel {

    public MeetingsPanel() {
        super(new BorderLayout(0, 16));

        JButton refresh = Theme.button("Refresh");
        refresh.setEnabled(false); // needs the server

        JPanel header = new JPanel(new BorderLayout());
        header.add(Theme.label("My Meetings", true, 32), BorderLayout.WEST);
        header.add(refresh, BorderLayout.EAST);

        JPanel list = Theme.card(new BorderLayout());
        list.add(new JLabel("No meetings yet.", SwingConstants.CENTER), BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }
}
