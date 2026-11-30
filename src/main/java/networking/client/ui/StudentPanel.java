// StudentPanel.java - The student's Discover tab for searching professionals and requesting meetings.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import networking.client.ApiClient;

public class StudentPanel extends JPanel {

    private final ApiClient api;
    private final JTextField industryField = new JTextField();
    private final JTextField jobTitleField = new JTextField();
    private final JTextField cityField = new JTextField();
    private final JCheckBox meetNow = new JCheckBox("Available now only");
    private final JPanel resultList = new JPanel();
    private final JLabel status = new JLabel(" ");

    public StudentPanel(ApiClient api) {
        super(new BorderLayout(8, 8));
        this.api = api;

        JButton search = new JButton("Search");
        search.addActionListener(e -> search(null));
        JPanel filters = Theme.card(new GridLayout(0, 1, 4, 4));
        filters.add(new JLabel("Industry"));
        filters.add(industryField);
        filters.add(new JLabel("Job title"));
        filters.add(jobTitleField);
        filters.add(new JLabel("City"));
        filters.add(cityField);
        filters.add(meetNow);
        filters.add(search);

        resultList.setLayout(new BoxLayout(resultList, BoxLayout.Y_AXIS));
        JPanel left = new JPanel(new BorderLayout());
        left.add(filters, BorderLayout.NORTH);
        add(left, BorderLayout.WEST);
        add(status, BorderLayout.NORTH);
        add(Theme.scroll(resultList), BorderLayout.CENTER);
        search(null);
    }

    // Takes a message to show afterwards, since refreshing the results would clear it
    private void search(String message) {
        JsonObject body = new JsonObject();
        body.addProperty("industry", industryField.getText());
        body.addProperty("jobTitle", jobTitleField.getText());
        body.addProperty("city", cityField.getText());
        body.addProperty("meetNow", meetNow.isSelected());
        api.call("/api/search", body, status, reply -> {
            resultList.removeAll();
            for (JsonElement element : reply.getAsJsonArray("professionals")) {
                resultList.add(card(element.getAsJsonObject()));
            }
            status.setText(message != null ? message
                    : "Professionals found: " + reply.getAsJsonArray("professionals").size());
            resultList.revalidate();
            resultList.repaint();
        });
    }

    private JPanel card(JsonObject pro) {
        String id = ApiClient.text(pro, "id");
        JPanel card = Theme.card(new GridLayout(0, 1));
        card.add(Theme.title(ApiClient.text(pro, "full_name")));
        card.add(new JLabel(ApiClient.text(pro, "job_title") + " at " + ApiClient.text(pro, "company")
                + ", " + ApiClient.text(pro, "industry")));
        card.add(new JLabel(ApiClient.text(pro, "neighborhood") + ", " + ApiClient.text(pro, "city")));
        card.add(new JLabel(ApiClient.text(pro, "bio").isEmpty() ? ApiClient.text(pro, "education")
                : ApiClient.text(pro, "bio")));
        if (ApiClient.text(pro, "available_now").equals("OPEN")) {
            JButton now = new JButton("Request Meet Now");
            now.addActionListener(e -> request(id, null));
            card.add(Theme.row(now));
        }
        for (JsonElement element : pro.getAsJsonArray("slots")) {
            JsonObject slot = element.getAsJsonObject();
            JButton request = new JButton("Request " + ApiClient.text(slot, "date") + " "
                    + ApiClient.text(slot, "time"));
            request.addActionListener(e -> request(id, ApiClient.text(slot, "id")));
            card.add(Theme.row(request));
        }
        return card;
    }

    // A null slot means a Meet Now request
    private void request(String proId, String slotId) {
        JsonObject body = new JsonObject();
        body.addProperty("professionalId", proId);
        if (slotId != null) {
            body.addProperty("slotId", slotId);
        }
        api.call("/api/meetings/request", body, status, reply -> search(ApiClient.text(reply, "message")));
    }
}
