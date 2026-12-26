package com.hopebridge.app;

import com.hopebridge.controller.admin.AdminController;
import com.hopebridge.controller.beneficiary.BeneficiaryController;
import com.hopebridge.controller.communication.CommunicationController;
import com.hopebridge.controller.donation.DonationController;
import com.hopebridge.controller.event.EventController;
import com.hopebridge.controller.volunteer.VolunteerController;
import com.hopebridge.database.Database;
import com.hopebridge.factory.UserFactory;
import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.event.observer.AttendeeNotifier;
import com.hopebridge.model.event.observer.VolunteerCallout;
import com.hopebridge.service.core.AuthService;
import com.hopebridge.service.core.LookupService;
import com.hopebridge.service.core.ModuleSettingsService;
import com.hopebridge.service.admin.AdminAccessProxy;
import com.hopebridge.service.admin.AdminOperations;
import com.hopebridge.service.admin.AdminService;
import com.hopebridge.service.beneficiary.BeneficiaryService;
import com.hopebridge.service.communication.CommunicationService;
import com.hopebridge.service.event.EventService;
import com.hopebridge.service.donation.DonationFacade;
import com.hopebridge.service.donation.DonationService;
import com.hopebridge.service.donation.PaymentService;
import com.hopebridge.service.volunteer.VolunteerService;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.view.admin.AdminModulePanel;
import com.hopebridge.view.beneficiary.BeneficiaryModulePanel;
import com.hopebridge.view.communication.CommunicationModulePanel;
import com.hopebridge.view.donation.DonationModulePanel;
import com.hopebridge.view.event.EventModulePanel;
import com.hopebridge.view.volunteer.VolunteerModulePanel;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Composition root: creates every service once, in the order of docs/module-wiring-contract.md section 4,
 * and registers each merged module's tab with MainFrame.
 *
 * Run from the repository root: the database file is created at data/hopebridge.db relative to the working directory.
 */
public final class Application {

    private Application() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Application::start);
    }

    private static void start() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Keep the default look and feel.
        }

        try {
            // 1-3. Core
            Database.getInstance();
            Session session = new Session();
            UserFactory userFactory = new UserFactory();
            AuthService authService = new AuthService(userFactory);
            LookupService lookupService = new LookupService();
            ModuleSettingsService moduleSettingsService = new ModuleSettingsService();

            // 4. Communication:
            CommunicationService communicationService = new CommunicationService(authService);
            NotificationSender notificationSender = communicationService;

            // 5. Volunteers (Member 4):
            VolunteerService volunteerService = new VolunteerService(lookupService);

            // 6. Events (Member 3):
            EventService eventService = new EventService();
            eventService.addObserver(new AttendeeNotifier(notificationSender));
            eventService.addObserver(new VolunteerCallout(notificationSender, volunteerService));

            // 7. Beneficiaries (Member 5):
            BeneficiaryService beneficiaryService = new BeneficiaryService(authService, lookupService, notificationSender);

            // 8. Donations and payments (Member 2)
            DonationService donationService = new DonationService();
            PaymentService paymentService = new PaymentService();
            DonationFacade donationFacade = new DonationFacade(donationService, paymentService, notificationSender);

            // 9. Administration:
            AdminService adminService = new AdminService(authService, moduleSettingsService, donationService,
                    paymentService, eventService, volunteerService, beneficiaryService, notificationSender);
            AdminOperations adminProxy = new AdminAccessProxy(adminService, session);

            // 10. Shell
            MainFrame frame = new MainFrame(session, authService, lookupService, moduleSettingsService);

            // 11. Module tabs. Each builder makes a NEW panel and controller on every login.
            frame.registerModuleTab(SystemModule.DONATIONS, user -> {
                DonationModulePanel panel = new DonationModulePanel();
                DonationController controller = new DonationController(panel, donationFacade, donationService,
                        lookupService, session);
                controller.refreshHistory();
                return panel;
            });

            frame.registerModuleTab(SystemModule.EVENTS, user -> {
                EventModulePanel panel = new EventModulePanel();
                new EventController(panel, eventService, lookupService, session);
                return panel;
            });

            frame.registerModuleTab(SystemModule.VOLUNTEERS, user -> {
                VolunteerModulePanel panel = new VolunteerModulePanel();
                new VolunteerController(panel, volunteerService, eventService, notificationSender,
                        lookupService, session);
                return panel;
            });

            frame.registerModuleTab(SystemModule.BENEFICIARIES, user -> {
                BeneficiaryModulePanel panel = new BeneficiaryModulePanel();
                new BeneficiaryController(panel, beneficiaryService, session);
                return panel;
            });

            frame.registerModuleTab(SystemModule.COMMUNICATION, user -> {
                CommunicationModulePanel panel = new CommunicationModulePanel();
                new CommunicationController(panel, communicationService, session);
                return panel;
            });

            frame.registerAdminTab(user -> {
                AdminModulePanel panel = new AdminModulePanel();
                new AdminController(panel, adminProxy, frame::refreshTabs);
                return panel;
            });

            // Only Application shuts the database down.
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent event) {
                    frame.dispose();
                    Database.shutdown();
                    System.exit(0);
                }
            });

            frame.showLogin();
            frame.setVisible(true);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null, "HopeBridge could not start: " + ex.getMessage(),
                    "HopeBridge", JOptionPane.ERROR_MESSAGE);
            Database.shutdown();
            System.exit(1);
        }
    }
}
