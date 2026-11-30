// MeetingsPanel.java - Shows meetings for both roles with accept, decline, approve and coffee shop options.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import networking.client.ApiClient;

public class MeetingsPanel extends JPanel {

    private final ApiClient api;
    private final boolean student;
    private final JPanel meetingList = new JPanel();
    private final JLabel status = new JLabel(" ");

    public MeetingsPanel(ApiClient api, String role) {
        super(new BorderLayout(8, 8));
        this.api = api;
        this.student = role.equals("Student");

        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> load());
        meetingList.setLayout(new BoxLayout(meetingList, BoxLayout.Y_AXIS));
        add(Theme.row(refresh, status), BorderLayout.NORTH);
        add(Theme.scroll(meetingList), BorderLayout.CENTER);
    }

    public void load() {
        api.call("/api/meetings", new JsonObject(), status, this::show);
    }

    // Sends one meeting action (approve, cancel...) and redraws the list from the reply
    private void act(String path, String meetingId, String... keysAndValues) {
        JsonObject body = new JsonObject();
        body.addProperty("meetingId", meetingId);
        for (int i = 0; i < keysAndValues.length; i += 2) {
            body.addProperty(keysAndValues[i], keysAndValues[i + 1]);
        }
        api.call(path, body, status, this::show);
    }

    private void show(JsonObject reply) {
        meetingList.removeAll();
        for (JsonElement element : reply.getAsJsonArray("meetings")) {
            meetingList.add(card(element.getAsJsonObject()));
        }
        meetingList.revalidate();
        meetingList.repaint();
    }

    private JPanel card(JsonObject m) {
        String id = ApiClient.text(m, "id");
        String state = ApiClient.text(m, "status");
        JPanel card = Theme.card(new GridLayout(0, 1));
        card.add(Theme.title(state.replace('_', ' ')));
        card.add(new JLabel("With " + ApiClient.text(m, "other_name") + " on " + ApiClient.text(m, "date") + " at "
                + ApiClient.text(m, "time") + (ApiClient.text(m, "type").equals("MEET_NOW") ? " (Meet Now)" : "")));
        if (!ApiClient.text(m, "note").isEmpty()) {
            card.add(new JLabel(ApiClient.text(m, "note")));
        }
        JButton cancel = new JButton("Cancel Meeting");
        cancel.addActionListener(e -> act("/api/meetings/cancel", id));

        if (state.equals("PENDING") && !student) {
            JButton accept = new JButton("Accept");
            accept.addActionListener(e -> act("/api/meetings/respond", id, "accept", "true"));
            JButton decline = new JButton("Decline");
            decline.addActionListener(e -> act("/api/meetings/respond", id, "accept", "false"));
            card.add(Theme.row(accept, decline));
        } else if (state.equals("PENDING")) {
            card.add(Theme.row(new JLabel("Waiting for a reply."), cancel));
        } else if (state.equals("LOCATION_NEEDED")) {
            addLocationChoice(card, m);
            card.add(Theme.row(cancel));
        } else if (state.equals("CONFIRMED")) {
            card.add(new JLabel("Meet at " + describe(proposedCafe(m))));
            card.add(Theme.row(cancel));
        }
        return card;
    }

    // Current proposal, the other options, and a box to suggest your own
    private void addLocationChoice(JPanel card, JsonObject m) {
        String id = ApiClient.text(m, "id");
        JsonObject proposed = proposedCafe(m);
        if (proposed != null) {
            card.add(new JLabel("Proposed: " + describe(proposed)));
            if (ApiClient.text(m, "my_approval").equals("1")) {
                card.add(new JLabel("You approved. Waiting for the other person."));
            } else {
                JButton approve = new JButton("Approve");
                approve.addActionListener(e -> act("/api/meetings/approve", id));
                card.add(Theme.row(approve));
            }
        }
        // Picking another option makes it the new proposal for the other person to approve
        for (JsonElement element : m.getAsJsonArray("cafes")) {
            JsonObject cafe = element.getAsJsonObject();
            if (!ApiClient.text(cafe, "id").equals(ApiClient.text(m, "proposed_cafe_id"))) {
                JButton suggest = new JButton("Suggest");
                suggest.addActionListener(e -> act("/api/meetings/propose", id, "cafeId", ApiClient.text(cafe, "id")));
                card.add(Theme.row(suggest, new JLabel(describe(cafe))));
            }
        }
        JTextField name = new JTextField(12);
        JTextField address = new JTextField(18);
        JButton suggestOwn = new JButton("Suggest");
        suggestOwn.addActionListener(e -> act("/api/meetings/propose", id,
                "name", name.getText(), "address", address.getText()));
        card.add(Theme.row(new JLabel("Your own idea:"), name, new JLabel("Address"), address, suggestOwn));
    }

    private static JsonObject proposedCafe(JsonObject m) {
        for (JsonElement element : m.getAsJsonArray("cafes")) {
            if (ApiClient.text(element.getAsJsonObject(), "id").equals(ApiClient.text(m, "proposed_cafe_id"))) {
                return element.getAsJsonObject();
            }
        }
        return null;
    }

    private static String describe(JsonObject cafe) {
        String text = ApiClient.text(cafe, "name") + ", " + ApiClient.text(cafe, "address");
        if (!ApiClient.text(cafe, "student_miles").isEmpty()) {
            text += " (student " + ApiClient.text(cafe, "student_miles") + " mi, professional "
                    + ApiClient.text(cafe, "professional_miles") + " mi, rated "
                    + ApiClient.text(cafe, "rating") + ")";
        }
        return text;
    }
}
