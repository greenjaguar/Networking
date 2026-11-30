package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Student tab: search filters on the left, results on the right. */
public class StudentPanel extends JPanel {

    public StudentPanel() {
        super(new BorderLayout(20, 0));

        JPanel filters = Theme.card(new GridLayout(0, 1, 0, 8));
        filters.add(Theme.label("Find a Professional", true, 18));
        filters.add(new JLabel("Industry"));
        filters.add(new JComboBox<>(new String[] {"All Industries"}));
        filters.add(new JLabel("Role"));
        filters.add(new JComboBox<>(new String[] {"All Roles"}));
        filters.add(new JLabel("City"));
        filters.add(new JComboBox<>(new String[] {"All Cities"}));
        filters.add(new JCheckBox("Meet Now"));
        JButton search = Theme.button("Search");
        search.setEnabled(false); // needs the server
        filters.add(search);

        JPanel results = Theme.card(new BorderLayout());
        results.add(Theme.label("Professionals", true, 22), BorderLayout.NORTH);
        results.add(new JLabel("No search yet.", SwingConstants.CENTER), BorderLayout.CENTER);

        // Wrapping the filters keeps them at their natural height instead of stretching.
        JPanel left = new JPanel(new BorderLayout());
        left.add(filters, BorderLayout.NORTH);
        add(left, BorderLayout.WEST);
        add(results, BorderLayout.CENTER);
    }
}
