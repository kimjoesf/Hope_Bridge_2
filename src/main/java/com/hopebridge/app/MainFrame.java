package com.hopebridge.app;

import com.hopebridge.controller.core.AuthController;
import com.hopebridge.controller.core.LookupController;
import com.hopebridge.controller.core.ProfileController;
import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.core.User;
import com.hopebridge.service.core.AuthService;
import com.hopebridge.service.core.LookupService;
import com.hopebridge.shared.ModuleSettings;
import com.hopebridge.view.core.LoginPanel;
import com.hopebridge.view.core.LookupModulePanel;
import com.hopebridge.view.core.ProfilePanel;
import com.hopebridge.view.core.RegisterPanel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The User Control Panel. After login it shows one tab per module the user's role can see
 * (and the admin has enabled), plus the core tabs: Lookup Tables (admin), Admin (admin) and Profile.
 *
 * Module tabs are registered by Application with registerModuleTab(...). A module without a
 * registered builder is skipped, so unmerged modules never show up as empty placeholder tabs.
 * Every builder creates a NEW panel and controller on each login.
 */
public class MainFrame extends JFrame {
    private static final String AUTH_CARD = "AUTH";
    private static final String APP_CARD = "APP";
    private static final String LOGIN_CARD = "LOGIN";
    private static final String REGISTER_CARD = "REGISTER";

    private final Session session;
    private final AuthService authService;
    private final LookupService lookupService;
    private final ModuleSettings moduleSettings;

    private final Map<SystemModule, Function<User, JComponent>> moduleTabFactories = new LinkedHashMap<>();
    private Function<User, JComponent> adminTabFactory;

    private final CardLayout rootLayout = new CardLayout();
    private final JPanel root = new JPanel(rootLayout);
    private final CardLayout authLayout = new CardLayout();
    private final JPanel authCards = new JPanel(authLayout);
    private final LoginPanel loginPanel = new LoginPanel();
    private final RegisterPanel registerPanel = new RegisterPanel();

    private final JLabel panelTitleLabel = new JLabel();
    private final JLabel userLabel = new JLabel();
    private final JButton logoutButton = new JButton("Log out");
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(Session session, AuthService authService, LookupService lookupService,
                     ModuleSettings moduleSettings) {
        super("HopeBridge");
        this.session = session;
        this.authService = authService;
        this.lookupService = lookupService;
        this.moduleSettings = moduleSettings;

        authCards.add(loginPanel, LOGIN_CARD);
        authCards.add(registerPanel, REGISTER_CARD);
        new AuthController(loginPanel, registerPanel, authService, session, this::onLoginSuccess,
                () -> authLayout.show(authCards, REGISTER_CARD),
                () -> authLayout.show(authCards, LOGIN_CARD));

        root.add(authCards, AUTH_CARD);
        root.add(buildAppCard(), APP_CARD);
        setContentPane(root);

        // Application decides what happens on close (it shuts the database down).
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1100, 720);
        setLocationRelativeTo(null);
    }

    private JPanel buildAppCard() {
        panelTitleLabel.setFont(panelTitleLabel.getFont().deriveFont(Font.BOLD, 18f));
        logoutButton.addActionListener(event -> logout());

        JPanel right = new JPanel();
        right.add(userLabel);
        right.add(logoutButton);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        topBar.add(panelTitleLabel, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);

        JPanel appCard = new JPanel(new BorderLayout());
        appCard.add(topBar, BorderLayout.NORTH);
        appCard.add(tabs, BorderLayout.CENTER);
        return appCard;
    }

    /** Registers the tab builder for a business module. Called by Application only for merged modules. */
    public void registerModuleTab(SystemModule module, Function<User, JComponent> builder) {
        moduleTabFactories.put(module, builder);
    }

    /** Registers the Admin tab builder (Member 6). */
    public void registerAdminTab(Function<User, JComponent> builder) {
        this.adminTabFactory = builder;
    }

    public void showLogin() {
        authLayout.show(authCards, LOGIN_CARD);
        rootLayout.show(root, AUTH_CARD);
    }

    public void onLoginSuccess(User user) {
        panelTitleLabel.setText(user.getControlPanelTitle());
        userLabel.setText("Logged in as " + user.getFullName());
        buildTabs(user);
        rootLayout.show(root, APP_CARD);
    }

    /** Rebuilds the tabs for the current user, keeping the selected tab if it still exists. */
    public void refreshTabs() {
        User user = session.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        int selected = tabs.getSelectedIndex();
        String selectedTitle = selected >= 0 ? tabs.getTitleAt(selected) : null;
        userLabel.setText("Logged in as " + user.getFullName());
        buildTabs(user);
        int index = selectedTitle == null ? -1 : tabs.indexOfTab(selectedTitle);
        if (index >= 0) {
            tabs.setSelectedIndex(index);
        }
    }

    public void logout() {
        session.logout();
        tabs.removeAll();
        loginPanel.clear();
        registerPanel.clear();
        showLogin();
    }

    private void buildTabs(User user) {
        tabs.removeAll();
        List<String> failures = new ArrayList<>();

        for (SystemModule module : user.getVisibleModules()) {
            Function<User, JComponent> builder = moduleTabFactories.get(module);
            if (builder == null || !moduleSettings.isEnabled(module)) {
                continue;
            }
            addTab(tabLabel(module, user), builder, user, failures);
        }
        if (user.isAdmin()) {
            addTab("Lookup Tables", u -> {
                LookupModulePanel panel = new LookupModulePanel();
                new LookupController(panel, lookupService);
                return panel;
            }, user, failures);
            if (adminTabFactory != null) {
                addTab("Admin", adminTabFactory, user, failures);
            }
        }
        addTab("Profile", u -> {
            ProfilePanel panel = new ProfilePanel();
            new ProfileController(panel, authService, session);
            return panel;
        }, user, failures);

        if (!failures.isEmpty()) {
            JOptionPane.showMessageDialog(this, "These tabs could not be opened: " + String.join(", ", failures),
                    "HopeBridge", JOptionPane.WARNING_MESSAGE);
        }
    }

    // One broken module must not stop the user from logging in, so each tab is built on its own.
    private void addTab(String title, Function<User, JComponent> builder, User user, List<String> failures) {
        try {
            tabs.addTab(title, builder.apply(user));
        } catch (RuntimeException ex) {
            System.err.println("Could not build tab " + title + ": " + ex);
            ex.printStackTrace();
            failures.add(title);
        }
    }

    private static String tabLabel(SystemModule module, User user) {
        return switch (module) {
            case COMMUNICATION -> user.isAdmin() ? "Communication" : "Inbox";
            case BENEFICIARIES -> user.isBeneficiary() ? "My Assistance" : "Beneficiaries";
            case VOLUNTEERS -> user.isVolunteer() ? "Volunteer" : "Volunteers";
            default -> module.getLabel();
        };
    }
}
