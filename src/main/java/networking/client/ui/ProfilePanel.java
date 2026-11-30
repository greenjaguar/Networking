// ProfilePanel.java - Shows and saves the logged-in user's profile for students and professionals.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.google.gson.JsonObject;

import networking.client.ApiClient;

// The name is set at sign-up and can't be edited here
public class ProfilePanel extends JPanel {

    // {field name on the server, label on screen}
    private static final String[][] STUDENT_FIELDS = {
        {"school", "School"}, {"major", "Major"}, {"interests", "Career interests (optional)"},
        {"city", "City and state (e.g. Lafayette, IN)"}, {"neighborhood", "Neighborhood"},
        {"radius", "Travel radius (miles)"}};
    private static final String[][] PRO_FIELDS = {
        {"job_title", "Job title"}, {"company", "Company"}, {"industry", "Industry"}, {"education", "Education"},
        {"bio", "Short bio (optional)"}, {"linkedin", "LinkedIn URL (optional)"},
        {"city", "City and state (e.g. Lafayette, IN)"}, {"neighborhood", "Neighborhood"},
        {"radius", "Travel radius (miles)"}};

    private final ApiClient api;
    private final Map<String, JTextField> fields = new LinkedHashMap<>();
    private final JLabel nameLabel = Theme.title(" ");
    private final JLabel status = new JLabel(" ");

    public ProfilePanel(ApiClient api, String role) {
        super(new BorderLayout());
        this.api = api;

        JPanel form = Theme.card(new GridLayout(0, 2, 8, 8));
        form.add(nameLabel);
        form.add(new JLabel(role));
        for (String[] field : role.equals("Student") ? STUDENT_FIELDS : PRO_FIELDS) {
            JTextField box = new JTextField();
            fields.put(field[0], box);
            form.add(new JLabel(field[1]));
            form.add(box);
        }
        JButton save = new JButton("Save Profile");
        save.addActionListener(e -> save());
        form.add(save);
        form.add(status);

        add(form, BorderLayout.NORTH);
        api.call("/api/profile", new JsonObject(), status, this::show);
    }

    private void show(JsonObject profile) {
        nameLabel.setText(ApiClient.text(profile, "full_name"));
        for (Map.Entry<String, JTextField> field : fields.entrySet()) {
            field.getValue().setText(ApiClient.text(profile, field.getKey()));
        }
    }

    private void save() {
        JsonObject body = new JsonObject();
        for (Map.Entry<String, JTextField> field : fields.entrySet()) {
            body.addProperty(field.getKey(), field.getValue().getText());
        }
        api.call("/api/profile/save", body, status, profile -> {
            show(profile);
            status.setText("Profile saved.");
        });
    }
}
