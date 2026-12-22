package com.hopebridge.controller.beneficiary;

import com.hopebridge.app.Session;
import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.model.beneficiary.BeneficiaryProfile;
import com.hopebridge.model.beneficiary.report.BeneficiaryImpactReportGenerator;
import com.hopebridge.model.beneficiary.report.ImpactReportGenerator;
import com.hopebridge.model.beneficiary.report.ProgramImpactReportGenerator;
import com.hopebridge.model.core.User;
import com.hopebridge.service.beneficiary.BeneficiaryService;
import com.hopebridge.view.beneficiary.BeneficiaryModulePanel;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Connects BeneficiaryModulePanel to BeneficiaryService and the impact report generators.
 * The admin works on any beneficiary; a beneficiary sees only their own record, read-only.
 */
public class BeneficiaryController {
    private final BeneficiaryModulePanel view;
    private final BeneficiaryService service;
    private final Session session;
    private final boolean staff;

    // While the table is refilled, selection events must not reload the form.
    private boolean reloading;

    public BeneficiaryController(BeneficiaryModulePanel view, BeneficiaryService service, Session session) {
        this.view = view;
        this.service = service;
        this.session = session;
        this.staff = session.isAdmin();

        view.setStaffMode(staff);
        LocalDate today = LocalDate.now();
        view.setReportPeriod(today.withDayOfMonth(1).toString(), today.toString());
        wireListeners();

        if (staff) {
            view.setNeeds(service.listNeeds());
            loadBeneficiaries(0);
        } else {
            loadOwnRecord();
        }
    }

    private void wireListeners() {
        view.addBeneficiarySelectionListener(() -> {
            if (!reloading) {
                showSelected();
            }
        });
        view.addRefreshListener(event -> run(() -> {
            view.setNeeds(service.listNeeds());
            loadBeneficiaries(view.getSelectedBeneficiaryId());
        }));
        view.addSaveProfileListener(event -> run(this::handleSaveProfile));
        view.addRecordAidListener(event -> run(this::handleRecordAid));
        view.addGenerateReportListener(event -> run(this::handleGenerateReport));
        view.addPrintReportListener(event -> handlePrintReport());
        view.addSaveReportListener(event -> handleSaveReport());
    }

    // ---------------------------------------------------------------- loading

    private void loadBeneficiaries(int selectId) {
        Map<Integer, BeneficiaryProfile> profiles = new HashMap<>();
        for (BeneficiaryProfile profile : service.listProfiles()) {
            profiles.put(profile.getUserId(), profile);
        }
        reloading = true;
        try {
            view.clearBeneficiaries();
            for (User user : service.listBeneficiaries()) {
                BeneficiaryProfile profile = profiles.get(user.getId());
                view.addBeneficiaryRow(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                        profile == null ? "-" : service.getNeedName(profile.getNeedId()),
                        profile == null ? "Not assessed" : profile.getStatus().getLabel());
            }
            view.selectBeneficiary(selectId);
        } finally {
            reloading = false;
        }
        showSelected();
    }

    private void showSelected() {
        int userId = view.getSelectedBeneficiaryId();
        if (userId <= 0) {
            view.clearSelection();
            return;
        }
        Optional<User> user = service.findBeneficiary(userId);
        String name = user.map(User::getFullName).orElse("User #" + userId);
        Optional<BeneficiaryProfile> profile = service.findProfile(userId);
        if (profile.isPresent()) {
            BeneficiaryProfile p = profile.get();
            view.showProfile(name, p.getNeedId(), service.getNeedName(p.getNeedId()), p.getStatus(), p.getNotes(), null);
        } else {
            view.showEmptyProfile(name, "Not assessed yet: choose a need and status, then save to create the profile.");
        }
        view.showAid(service.listAidByBeneficiary(userId));
    }

    /** "My Assistance": the logged-in beneficiary's own profile and aid, read-only. */
    private void loadOwnRecord() {
        int userId = session.getCurrentUserId();
        String name = service.findBeneficiary(userId).map(User::getFullName).orElse("");
        Optional<BeneficiaryProfile> profile = service.findProfile(userId);
        if (profile.isPresent()) {
            BeneficiaryProfile p = profile.get();
            view.setNeeds(List.of());
            view.showProfile(name, p.getNeedId(), service.getNeedName(p.getNeedId()), p.getStatus(), p.getNotes(), null);
            view.setStatusBanner("Your assistance status: " + p.getStatus().getLabel()
                    + "   |   Need: " + service.getNeedName(p.getNeedId()));
        } else {
            view.showEmptyProfile(name, null);
            view.setStatusBanner("Your needs have not been assessed yet. Our team will contact you.");
        }
        view.showAid(service.listAidByBeneficiary(userId));
        view.showReport(new BeneficiaryImpactReportGenerator(service, userId).generateReport());
    }

    // ---------------------------------------------------------------- actions (staff)

    private void handleSaveProfile() {
        requireStaff();
        int userId = requireSelection();
        BeneficiaryProfile profile = new BeneficiaryProfile(userId, view.getSelectedNeedId(),
                view.getSelectedStatus(), view.getNotes());
        if (profile.getStatus() == null) {
            throw new IllegalArgumentException("Please choose a status");
        }
        service.saveProfile(profile);
        loadBeneficiaries(userId);
        info("Profile saved.");
    }

    private void handleRecordAid() {
        requireStaff();
        AidDistribution aid = new AidDistribution();
        aid.setBeneficiaryId(requireSelection());
        aid.setResource(view.getResourceText());
        aid.setQuantity(parseQuantity(view.getQuantityText()));
        aid.setNotes(view.getAidNotes());
        String dateText = view.getAidDateText().trim();
        if (!dateText.isEmpty()) {
            LocalDate date = parseDate(dateText, "Date");
            aid.setDistributedAt(date.equals(LocalDate.now()) ? null : date.atTime(12, 0));
        }
        service.recordAid(aid);
        view.clearAidForm();
        loadBeneficiaries(aid.getBeneficiaryId());
        info("Aid recorded and the beneficiary has been notified.");
    }

    // ---------------------------------------------------------------- reports

    private void handleGenerateReport() {
        ImpactReportGenerator generator;
        if (!staff) {
            generator = new BeneficiaryImpactReportGenerator(service, session.getCurrentUserId());
        } else if (view.getSelectedReportType() == BeneficiaryModulePanel.ReportType.PROGRAM) {
            generator = new ProgramImpactReportGenerator(service,
                    parseDate(view.getFromDateText(), "From date"), parseDate(view.getToDateText(), "To date"));
        } else {
            generator = new BeneficiaryImpactReportGenerator(service, requireSelection());
        }
        view.showReport(generator.generateReport());
        view.showReportTab();
    }

    private void handlePrintReport() {
        if (view.getReportText().isBlank()) {
            warn("Generate a report first.");
            return;
        }
        try {
            view.printReport();
        } catch (PrinterException ex) {
            error("Could not print the report: " + ex.getMessage());
        }
    }

    private void handleSaveReport() {
        if (view.getReportText().isBlank()) {
            warn("Generate a report first.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("impact-report-" + LocalDate.now() + ".txt"));
        if (chooser.showSaveDialog(view) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(), view.getReportText(), StandardCharsets.UTF_8);
            info("Report saved to " + chooser.getSelectedFile().getAbsolutePath());
        } catch (IOException ex) {
            error("Could not save the report: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- helpers

    private void requireStaff() {
        if (!staff) {
            throw new IllegalArgumentException("Only staff can change beneficiary records");
        }
    }

    private int requireSelection() {
        int userId = view.getSelectedBeneficiaryId();
        if (userId <= 0) {
            throw new IllegalArgumentException("Please select a beneficiary first");
        }
        return userId;
    }

    private static BigDecimal parseQuantity(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Quantity is required");
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Quantity must be a number");
        }
    }

    private static LocalDate parseDate(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(field + " must be a date like 2026-01-31");
        }
    }

    /** Runs an action with the agreed error style: readable warning for bad input, error for failures. */
    private void run(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException ex) {
            warn(ex.getMessage());
        } catch (IllegalStateException ex) {
            ex.printStackTrace();
            error("Something went wrong: " + ex.getMessage());
        }
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(view, message, "Beneficiaries", JOptionPane.INFORMATION_MESSAGE);
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(view, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(view, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
