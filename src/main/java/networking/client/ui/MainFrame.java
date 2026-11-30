// MainFrame.java - Handles the login screen and switches between the main application tabs.
package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import com.google.gson.JsonObject;

import networking.client.ApiClient;

public class MainFrame extends JFrame {

    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JTextField nameField = new JTextField(15);
    private final JComboBox<String> roleBox = new JComboBox<>(new String[] {"Student", "Professional"});
    private final JTextField serverField = new JTextField("localhost:8080", 15);
    private final JLabel status = new JLabel(" ");
    private ApiClient api;

    public MainFrame() {
        super("Networking");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        showLogin();
    }

    private void showLogin() {
        JButton logIn = new JButton("Log In");
        logIn.addActionListener(e -> submit("/api/login"));
        JButton signUp = new JButton("Sign Up");
        signUp.addActionListener(e -> submit("/api/register"));

        JPanel form = Theme.card(new GridLayout(0, 2, 8, 8));
        form.add(Theme.title("NETWORKING"));
        form.add(new JLabel("Coffee chats with professionals"));
        form.add(new JLabel("Username"));
        form.add(usernameField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(new JLabel("Full name (sign up only)"));
        form.add(nameField);
        form.add(new JLabel("I am a (sign up only)"));
        form.add(roleBox);
        form.add(new JLabel("Server"));
        form.add(serverField);
        form.add(logIn);
        form.add(signUp);

        JPanel page = new JPanel(new BorderLayout());
        page.add(form, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        JPanel center = new JPanel(new GridBagLayout()); // keeps the form centered
        center.add(page);
        setContentPane(center);
        revalidate();
    }

    private void submit(String path) {
        JsonObject body = new JsonObject();
        body.addProperty("username", usernameField.getText());
        body.addProperty("password", new String(passwordField.getPassword()));
        body.addProperty("full_name", nameField.getText());
        body.addProperty("role", (String) roleBox.getSelectedItem());
        api = new ApiClient(serverField.getText().trim());
        api.call(path, body, status, reply -> {
            api.setToken(ApiClient.text(reply, "token"));
            showDashboard(reply);
        });
    }

    private void showDashboard(JsonObject user) {
        String role = ApiClient.text(user, "role");
        MeetingsPanel meetings = new MeetingsPanel(api, role);
        JTabbedPane tabs = new JTabbedPane();
        if (role.equals("Student")) {
            tabs.add("Discover", new StudentPanel(api));
        } else {
            tabs.add("Availability", new ProfessionalPanel(api));
        }
        tabs.add("Meetings", meetings);
        tabs.add("Profile", new ProfilePanel(api, role));
        // Reload when a tab is opened so changes from the other person show up
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() == meetings) {
                meetings.load();
            } else if (tabs.getSelectedComponent() instanceof ProfessionalPanel availability) {
                availability.load();
            }
        });
        // New users start on Profile since they need one before searching or booking
        if (ApiClient.text(user, "profile_complete").equals("0")) {
            tabs.setSelectedIndex(2);
        }

        JButton logOut = new JButton("Log Out");
        logOut.addActionListener(e -> {
            passwordField.setText("");
            status.setText(" ");
            showLogin();
        });
        JPanel top = new JPanel(new BorderLayout());
        top.add(Theme.title("NETWORKING  ·  " + ApiClient.text(user, "full_name") + " (" + role + ")"),
                BorderLayout.WEST);
        top.add(logOut, BorderLayout.EAST);

        JPanel page = new JPanel(new BorderLayout(0, 8));
        page.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        page.add(top, BorderLayout.NORTH);
        page.add(tabs, BorderLayout.CENTER);
        setContentPane(page);
        revalidate();
    }
}
