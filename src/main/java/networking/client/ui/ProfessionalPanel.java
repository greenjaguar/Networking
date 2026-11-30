// ProfessionalPanel.java - The professional's Availability tab for Available Now and 30-minute slots.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import networking.client.ApiClient;

public class ProfessionalPanel extends JPanel {

    private final ApiClient api;
    private final JCheckBox availableNow = new JCheckBox("Available Now (meet within 30 minutes)");
    private final JComboBox<String> dateBox = new JComboBox<>();
    private final JComboBox<String> timeBox = new JComboBox<>();
    private final JPanel slotList = new JPanel();
    private final JLabel status = new JLabel(" ");

    public ProfessionalPanel(ApiClient api) {
        super(new BorderLayout(8, 8));
        this.api = api;

        for (int day = 0; day < 14; day++) {
            dateBox.addItem(LocalDate.now().plusDays(day).toString());
        }
        for (LocalTime t = LocalTime.of(7, 0); t.isBefore(LocalTime.of(21, 0)); t = t.plusMinutes(30)) {
            timeBox.addItem(t.toString());
        }
        availableNow.addActionListener(e -> {
            JsonObject body = new JsonObject();
            body.addProperty("on", availableNow.isSelected());
            api.call("/api/available-now", body, status, this::show);
        });
        JButton add = new JButton("Add Slot");
        add.addActionListener(e -> {
            JsonObject body = new JsonObject();
            body.addProperty("date", (String) dateBox.getSelectedItem());
            body.addProperty("time", (String) timeBox.getSelectedItem());
            api.call("/api/slots/add", body, status, this::show);
        });
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> load());

        JPanel controls = Theme.card(new GridLayout(0, 1, 4, 4));
        controls.add(availableNow);
        controls.add(Theme.title("Add a 30-minute slot"));
        controls.add(dateBox);
        controls.add(timeBox);
        controls.add(add);
        controls.add(refresh);

        slotList.setLayout(new BoxLayout(slotList, BoxLayout.Y_AXIS));
        JPanel left = new JPanel(new BorderLayout());
        left.add(controls, BorderLayout.NORTH);
        add(left, BorderLayout.WEST);
        add(status, BorderLayout.NORTH);
        add(Theme.scroll(slotList), BorderLayout.CENTER);
        load();
    }

    public void load() {
        api.call("/api/slots", new JsonObject(), status, this::show);
    }

    private void show(JsonObject reply) {
        String now = ApiClient.text(reply, "availableNow");
        availableNow.setSelected(!now.equals("OFF"));
        if (now.equals("RESERVED")) {
            status.setText("A student asked to meet now. See Meetings.");
        }
        slotList.removeAll();
        for (JsonElement element : reply.getAsJsonArray("slots")) {
            JsonObject slot = element.getAsJsonObject();
            JPanel row = Theme.row(new JLabel(ApiClient.text(slot, "date") + " " + ApiClient.text(slot, "time")
                    + "  " + ApiClient.text(slot, "status")));
            if (ApiClient.text(slot, "status").equals("OPEN")) {
                JButton delete = new JButton("Delete");
                delete.addActionListener(e -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("slotId", ApiClient.text(slot, "id"));
                    api.call("/api/slots/delete", body, status, this::show);
                });
                row.add(delete);
            }
            slotList.add(row);
        }
        slotList.revalidate();
        slotList.repaint();
    }
}
