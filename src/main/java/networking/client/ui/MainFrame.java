package networking.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import networking.client.ApiClient;

/** The app's only window. Shows the login screen, then the dashboard after login. */
public class MainFrame extends JFrame {

    // CardLayout swaps screens inside one window instead of opening new windows.
    private final CardLayout screens = new CardLayout();
    private final JPanel screenPanel = new JPanel(screens);

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JComboBox<String> roleBox = new JComboBox<>(new String[] {"Student", "Professional"});
    private final JTextField serverField = new JTextField("localhost:8080");
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton continueButton = Theme.button("Continue");
    private final JButton logInTab = Theme.button("Log In");
    private final JButton signUpTab = Theme.button("Sign Up");
    private final JPanel form = Theme.card(new GridLayout(0, 1, 0, 8));
    private final JPanel roleRow = new JPanel(new BorderLayout(12, 0));
    private boolean signingUp = false;

    public MainFrame() {
        super("Networking");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 760);
        setMinimumSize(getSize());
        setLocationRelativeTo(null);

        screenPanel.add(buildLoginScreen(), "login");
        add(screenPanel);
        showSignUp(false);
    }

    private JPanel buildLoginScreen() {
        JPanel intro = new JPanel(new BorderLayout(0, 16));
        intro.add(Theme.label("NETWORKING", true, 64), BorderLayout.NORTH);
        intro.add(Theme.label("<html>Connecting students and professionals<br>for coffee chats.</html>",
                false, 22), BorderLayout.CENTER);

        JPanel tabs = new JPanel(new GridLayout(1, 2));
        tabs.add(logInTab);
        tabs.add(signUpTab);
        logInTab.addActionListener(e -> showSignUp(false));
        signUpTab.addActionListener(e -> showSignUp(true));

        roleRow.setOpaque(false);
        roleRow.add(new JLabel("I am a"), BorderLayout.WEST);
        roleRow.add(roleBox, BorderLayout.CENTER);

        JPanel serverRow = new JPanel(new BorderLayout(12, 0));
        serverRow.setOpaque(false);
        serverRow.add(new JLabel("Server"), BorderLayout.WEST);
        serverRow.add(serverField, BorderLayout.CENTER);

        continueButton.addActionListener(e -> submit());
        passwordField.addActionListener(e -> submit());
        errorLabel.setForeground(new Color(0x9B2C1F));
        errorLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));

        form.add(tabs);
        form.add(new JLabel("Username"));
        form.add(usernameField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(errorLabel);
        form.add(continueButton);
        form.add(serverRow);
        form.add(new JLabel("Preview: accounts are not saved yet."));

        // GridBagLayout with default settings centers each side without stretching it.
        JPanel left = new JPanel(new GridBagLayout());
        left.add(intro);
        JPanel right = new JPanel(new GridBagLayout());
        right.add(form);

        JPanel screen = new JPanel(new GridLayout(1, 2));
        screen.add(left);
        screen.add(right);
        return screen;
    }

    private void showSignUp(boolean signUp) {
        signingUp = signUp;
        highlight(signUp ? signUpTab : logInTab, logInTab, signUpTab);
        // The role choice only appears when creating an account.
        form.remove(roleRow);
        if (signUp) {
            form.add(roleRow, 5);
        }
        errorLabel.setText(" ");
        form.revalidate();
        form.repaint();
    }

    private void submit() {
        String username = usernameField.getText().trim();
        if (username.isEmpty() || passwordField.getPassword().length == 0) {
            errorLabel.setText("Enter a username and password.");
            return;
        }
        // Until accounts exist (Milestone 3), logging in always opens the student view.
        String role = signingUp ? (String) roleBox.getSelectedItem() : "Student";
        ApiClient api = new ApiClient(serverField.getText().trim());

        errorLabel.setText("Connecting...");
        continueButton.setEnabled(false);
        // SwingWorker runs the network call in the background so the window doesn't freeze.
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                api.get("/api/health");
                return null;
            }

            protected void done() {
                continueButton.setEnabled(true);
                try {
                    get();
                    errorLabel.setText(" ");
                    screenPanel.add(buildDashboard(username, role), "dashboard");
                    screens.show(screenPanel, "dashboard");
                } catch (Exception e) {
                    errorLabel.setText(e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private JPanel buildDashboard(String username, String role) {
        boolean isStudent = role.equals("Student");
        String firstTab = isStudent ? "Discover" : "Availability";
        String[] tabNames = {firstTab, "Meetings", "Profile"};

        CardLayout pageLayout = new CardLayout();
        JPanel pages = new JPanel(pageLayout);
        pages.add(isStudent ? new StudentPanel() : new ProfessionalPanel(), firstTab);
        pages.add(new MeetingsPanel(), "Meetings");
        pages.add(new ProfilePanel(username, role), "Profile");

        JButton[] tabButtons = new JButton[tabNames.length];
        JPanel tabs = new JPanel(new GridLayout(1, tabNames.length));
        for (int i = 0; i < tabNames.length; i++) {
            String name = tabNames[i];
            JButton tab = Theme.button(name);
            tab.addActionListener(e -> {
                pageLayout.show(pages, name);
                highlight(tab, tabButtons);
            });
            tabButtons[i] = tab;
            tabs.add(tab);
        }
        highlight(tabButtons[0], tabButtons);

        JButton logOut = Theme.button("Log Out");
        logOut.addActionListener(e -> logOut());
        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        JLabel userLabel = new JLabel(username + " (" + role + ")");
        // A little right padding stops the last letter from being clipped.
        userLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
        account.add(userLabel);
        account.add(logOut);

        JPanel top = new JPanel(new BorderLayout(24, 0));
        top.add(Theme.label("NETWORKING", true, 24), BorderLayout.WEST);
        top.add(tabs, BorderLayout.CENTER);
        top.add(account, BorderLayout.EAST);

        JPanel dashboard = new JPanel(new BorderLayout(0, 20));
        dashboard.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));
        dashboard.add(top, BorderLayout.NORTH);
        dashboard.add(pages, BorderLayout.CENTER);
        return dashboard;
    }

    private void logOut() {
        // Rebuilding the dashboard on every login keeps one user's data from leaking to the next.
        screenPanel.remove(1);
        usernameField.setText("");
        passwordField.setText("");
        roleBox.setSelectedIndex(0);
        showSignUp(false);
        screens.show(screenPanel, "login");
    }

    /** Fills the selected button tan and the others white. */
    private static void highlight(JButton selected, JButton... group) {
        for (JButton button : group) {
            button.setBackground(button == selected ? Theme.TAN : Theme.WHITE);
        }
    }
}
