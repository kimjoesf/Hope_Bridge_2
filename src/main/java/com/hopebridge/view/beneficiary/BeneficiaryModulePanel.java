package com.hopebridge.view.beneficiary;

import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.model.beneficiary.BeneficiaryStatus;
import com.hopebridge.model.core.LookupItem;
import com.hopebridge.view.core.LabelRenderer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.print.PrinterException;
import java.util.ArrayList;
import java.util.List;

/**
 * Root panel of the beneficiary module. Staff mode (admin) shows the beneficiary list, the profile
 * form, aid recording and both reports. Beneficiary mode ("My Assistance") shows only the user's
 * own status, aid history and their own impact report, read-only.
 */
public class BeneficiaryModulePanel extends JPanel {

    public enum ReportType {
        BENEFICIARY("Beneficiary Impact Report"),
        PROGRAM("Program Impact Report");

        private final String label;

        ReportType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private static final int PROFILE_TAB = 0;

    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusBanner = new JLabel(" ");

    // Beneficiary list
    private final DefaultTableModel beneficiaryModel = readOnlyModel("ID", "Name", "Email", "Phone", "Need", "Status");
    private final JTable beneficiaryTable = new JTable(beneficiaryModel);
    private final JScrollPane beneficiaryScroll = new JScrollPane(beneficiaryTable);
    private final JButton refreshButton = new JButton("Refresh");
    private final JPanel listPanel = new JPanel(new BorderLayout(4, 4));
    private JSplitPane profileSplit;

    // Profile form
    private final JLabel profileNameLabel = new JLabel("No beneficiary selected");
    private final JComboBox<LookupItem> needCombo = new JComboBox<>();
    private final JComboBox<BeneficiaryStatus> statusCombo = new JComboBox<>(BeneficiaryStatus.values());
    private final JTextArea notesArea = new JTextArea(4, 32);
    private final JButton saveProfileButton = new JButton("Save profile");
    private final JLabel profileHintLabel = new JLabel(" ");

    // Aid
    private final JLabel aidNameLabel = new JLabel("No beneficiary selected");
    private final DefaultTableModel aidModel = readOnlyModel("Date", "Resource", "Quantity", "Notes");
    private final JTable aidTable = new JTable(aidModel);
    private final JTextField resourceField = new JTextField(16);
    private final JTextField quantityField = new JTextField(6);
    private final JTextField aidDateField = new JTextField(10);
    private final JTextField aidNotesField = new JTextField(22);
    private final JButton recordAidButton = new JButton("Record aid");
    private final JPanel aidFormPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

    // Reports
    private final JComboBox<ReportType> reportTypeCombo = new JComboBox<>(ReportType.values());
    private final JLabel fromLabel = new JLabel("From (yyyy-MM-dd):");
    private final JTextField fromField = new JTextField(10);
    private final JLabel toLabel = new JLabel("To:");
    private final JTextField toField = new JTextField(10);
    private final JLabel reportTypeLabel = new JLabel("Report:");
    private final JButton generateButton = new JButton("Generate");
    private final JButton printButton = new JButton("Print...");
    private final JButton saveReportButton = new JButton("Save...");
    private final JTextArea reportArea = new JTextArea(24, 72);

    private final List<Runnable> selectionListeners = new ArrayList<>();
    private boolean staffMode = true;

    public BeneficiaryModulePanel() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        statusBanner.setFont(statusBanner.getFont().deriveFont(Font.BOLD, 16f));
        statusBanner.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 4));
        statusBanner.setVisible(false);
        add(statusBanner, BorderLayout.NORTH);

        tabs.addTab("Beneficiaries", buildProfileTab());
        tabs.addTab("Aid Distributions", buildAidTab());
        tabs.addTab("Impact Reports", buildReportTab());
        add(tabs, BorderLayout.CENTER);

        beneficiaryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        beneficiaryTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                selectionListeners.forEach(Runnable::run);
            }
        });
        hideIdColumn(beneficiaryTable);

        needCombo.setRenderer(new LabelRenderer<LookupItem>(LookupItem::getName));
        statusCombo.setRenderer(new LabelRenderer<BeneficiaryStatus>(BeneficiaryStatus::getLabel));
        reportTypeCombo.setRenderer(new LabelRenderer<ReportType>(ReportType::getLabel));
        reportTypeCombo.addActionListener(event -> updateReportFields());
        updateReportFields();
    }

    // ---------------------------------------------------------------- layout

    private JPanel buildProfileTab() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(new JLabel("Beneficiaries (select one to view or assess):"));
        toolbar.add(refreshButton);
        listPanel.add(toolbar, BorderLayout.NORTH);
        listPanel.add(beneficiaryScroll, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Assessment"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        profileNameLabel.setFont(profileNameLabel.getFont().deriveFont(Font.BOLD));

        int row = 0;
        addRow(form, gbc, row++, new JLabel("Beneficiary:"), profileNameLabel);
        addRow(form, gbc, row++, new JLabel("Need:"), needCombo);
        addRow(form, gbc, row++, new JLabel("Status:"), statusCombo);
        addRow(form, gbc, row++, new JLabel("Notes:"), new JScrollPane(notesArea));
        addRow(form, gbc, row++, new JLabel(""), saveProfileButton);
        addRow(form, gbc, row, new JLabel(""), profileHintLabel);

        JPanel formHolder = new JPanel(new BorderLayout());
        formHolder.add(form, BorderLayout.NORTH);

        profileSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, listPanel, formHolder);
        profileSplit.setResizeWeight(0.5);
        profileSplit.setBorder(null);
        JPanel tab = new JPanel(new BorderLayout());
        tab.add(profileSplit, BorderLayout.CENTER);
        return tab;
    }

    private JPanel buildAidTab() {
        aidNameLabel.setFont(aidNameLabel.getFont().deriveFont(Font.BOLD));
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.add(new JLabel("Aid history for:"));
        header.add(aidNameLabel);

        aidFormPanel.setBorder(BorderFactory.createTitledBorder("Record aid distribution"));
        aidFormPanel.add(new JLabel("Resource:"));
        aidFormPanel.add(resourceField);
        aidFormPanel.add(new JLabel("Quantity:"));
        aidFormPanel.add(quantityField);
        aidFormPanel.add(new JLabel("Date (yyyy-MM-dd, blank = now):"));
        aidFormPanel.add(aidDateField);
        aidFormPanel.add(new JLabel("Notes:"));
        aidFormPanel.add(aidNotesField);
        aidFormPanel.add(recordAidButton);

        JPanel tab = new JPanel(new BorderLayout(4, 4));
        tab.add(header, BorderLayout.NORTH);
        tab.add(new JScrollPane(aidTable), BorderLayout.CENTER);
        tab.add(aidFormPanel, BorderLayout.SOUTH);
        return tab;
    }

    private JPanel buildReportTab() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(reportTypeLabel);
        controls.add(reportTypeCombo);
        controls.add(fromLabel);
        controls.add(fromField);
        controls.add(toLabel);
        controls.add(toField);
        controls.add(generateButton);
        controls.add(printButton);
        controls.add(saveReportButton);

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel tab = new JPanel(new BorderLayout(4, 4));
        tab.add(controls, BorderLayout.NORTH);
        tab.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        return tab;
    }

    private static void addRow(JPanel form, GridBagConstraints gbc, int row, JLabel label, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        form.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, gbc);
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void hideIdColumn(JTable table) {
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(0));
    }

    private void updateReportFields() {
        boolean program = staffMode && getSelectedReportType() == ReportType.PROGRAM;
        fromLabel.setVisible(program);
        fromField.setVisible(program);
        toLabel.setVisible(program);
        toField.setVisible(program);
    }

    // ---------------------------------------------------------------- mode

    /** Staff mode shows everything; beneficiary mode is read-only and limited to the user's own record. */
    public void setStaffMode(boolean staff) {
        this.staffMode = staff;
        listPanel.setVisible(staff);
        profileSplit.setDividerSize(staff ? new JSplitPane().getDividerSize() : 0);
        saveProfileButton.setVisible(staff);
        needCombo.setEnabled(staff);
        statusCombo.setEnabled(staff);
        notesArea.setEditable(staff);
        aidFormPanel.setVisible(staff);
        reportTypeLabel.setVisible(staff);
        reportTypeCombo.setVisible(staff);
        statusBanner.setVisible(!staff);
        if (!staff) {
            reportTypeCombo.setSelectedItem(ReportType.BENEFICIARY);
            tabs.setTitleAt(PROFILE_TAB, "My Status");
            tabs.setTitleAt(1, "Aid Received");
            tabs.setTitleAt(2, "My Impact Report");
        }
        updateReportFields();
    }

    public void setStatusBanner(String text) {
        statusBanner.setText(text);
    }

    // ---------------------------------------------------------------- beneficiary list

    public void clearBeneficiaries() {
        beneficiaryModel.setRowCount(0);
    }

    public void addBeneficiaryRow(int userId, String name, String email, String phone, String need, String status) {
        beneficiaryModel.addRow(new Object[]{userId, name, email, phone == null ? "" : phone, need, status});
    }

    /** The selected beneficiary's user id, or 0 when none is selected. */
    public int getSelectedBeneficiaryId() {
        int row = beneficiaryTable.getSelectedRow();
        return row < 0 ? 0 : (Integer) beneficiaryModel.getValueAt(beneficiaryTable.convertRowIndexToModel(row), 0);
    }

    public void selectBeneficiary(int userId) {
        for (int row = 0; row < beneficiaryModel.getRowCount(); row++) {
            if ((Integer) beneficiaryModel.getValueAt(row, 0) == userId) {
                int viewRow = beneficiaryTable.convertRowIndexToView(row);
                beneficiaryTable.setRowSelectionInterval(viewRow, viewRow);
                beneficiaryTable.scrollRectToVisible(beneficiaryTable.getCellRect(viewRow, 0, true));
                return;
            }
        }
        beneficiaryTable.clearSelection();
    }

    public void addBeneficiarySelectionListener(Runnable listener) {
        selectionListeners.add(listener);
    }

    public void addRefreshListener(ActionListener listener) {
        refreshButton.addActionListener(listener);
    }

    // ---------------------------------------------------------------- profile form

    public void setNeeds(List<LookupItem> needs) {
        needCombo.removeAllItems();
        for (LookupItem need : needs) {
            needCombo.addItem(need);
        }
        needCombo.setSelectedIndex(-1);
    }

    /**
     * Shows a profile. {@code needId}/{@code needName} describe the stored need; if it is no longer an
     * active choice it is added to the list so the form still shows it.
     */
    public void showProfile(String beneficiaryName, int needId, String needName,
                            BeneficiaryStatus status, String notes, String hint) {
        setSelectedName(beneficiaryName);
        selectNeed(needId, needName);
        statusCombo.setSelectedItem(status);
        notesArea.setText(notes == null ? "" : notes);
        profileHintLabel.setText(hint == null ? " " : hint);
        saveProfileButton.setEnabled(true);
    }

    /** Shows a beneficiary who has no profile yet (the form is ready for the first assessment). */
    public void showEmptyProfile(String beneficiaryName, String hint) {
        setSelectedName(beneficiaryName);
        needCombo.setSelectedIndex(-1);
        statusCombo.setSelectedItem(BeneficiaryStatus.ASSESSED);
        notesArea.setText("");
        profileHintLabel.setText(hint == null ? " " : hint);
        saveProfileButton.setEnabled(true);
    }

    public void clearSelection() {
        setSelectedName("No beneficiary selected");
        needCombo.setSelectedIndex(-1);
        statusCombo.setSelectedIndex(-1);
        notesArea.setText("");
        profileHintLabel.setText(" ");
        saveProfileButton.setEnabled(false);
        aidModel.setRowCount(0);
    }

    private void setSelectedName(String name) {
        profileNameLabel.setText(name);
        aidNameLabel.setText(name);
    }

    private void selectNeed(int needId, String needName) {
        for (int i = 0; i < needCombo.getItemCount(); i++) {
            if (needCombo.getItemAt(i).getId() == needId) {
                needCombo.setSelectedIndex(i);
                return;
            }
        }
        LookupItem inactive = new LookupItem(needId, staffMode ? needName + " (inactive)" : needName, null, false);
        needCombo.addItem(inactive);
        needCombo.setSelectedItem(inactive);
    }

    /** The selected need id, or 0 when none is selected. */
    public int getSelectedNeedId() {
        LookupItem item = (LookupItem) needCombo.getSelectedItem();
        return item == null ? 0 : item.getId();
    }

    public BeneficiaryStatus getSelectedStatus() {
        return (BeneficiaryStatus) statusCombo.getSelectedItem();
    }

    public String getNotes() {
        return notesArea.getText();
    }

    public void addSaveProfileListener(ActionListener listener) {
        saveProfileButton.addActionListener(listener);
    }

    // ---------------------------------------------------------------- aid

    public void showAid(List<AidDistribution> aid) {
        aidModel.setRowCount(0);
        for (AidDistribution item : aid) {
            aidModel.addRow(new Object[]{
                    item.getDistributedAt() == null ? "" : item.getDistributedAt().toLocalDate().toString(),
                    item.getResource(),
                    item.getQuantity() == null ? "" : item.getQuantity().stripTrailingZeros().toPlainString(),
                    item.getNotes() == null ? "" : item.getNotes()
            });
        }
    }

    public String getResourceText() {
        return resourceField.getText();
    }

    public String getQuantityText() {
        return quantityField.getText();
    }

    public String getAidDateText() {
        return aidDateField.getText();
    }

    public String getAidNotes() {
        return aidNotesField.getText();
    }

    public void clearAidForm() {
        resourceField.setText("");
        quantityField.setText("");
        aidDateField.setText("");
        aidNotesField.setText("");
    }

    public void addRecordAidListener(ActionListener listener) {
        recordAidButton.addActionListener(listener);
    }

    // ---------------------------------------------------------------- reports

    public ReportType getSelectedReportType() {
        return (ReportType) reportTypeCombo.getSelectedItem();
    }

    public void setReportPeriod(String from, String to) {
        fromField.setText(from);
        toField.setText(to);
    }

    public String getFromDateText() {
        return fromField.getText();
    }

    public String getToDateText() {
        return toField.getText();
    }

    public void showReport(String text) {
        reportArea.setText(text);
        reportArea.setCaretPosition(0);
    }

    public String getReportText() {
        return reportArea.getText();
    }

    public void showReportTab() {
        tabs.setSelectedIndex(2);
    }

    /** Opens the system print dialog (which also offers "Print to PDF"). Returns false if cancelled. */
    public boolean printReport() throws PrinterException {
        return reportArea.print();
    }

    public void addGenerateReportListener(ActionListener listener) {
        generateButton.addActionListener(listener);
    }

    public void addPrintReportListener(ActionListener listener) {
        printButton.addActionListener(listener);
    }

    public void addSaveReportListener(ActionListener listener) {
        saveReportButton.addActionListener(listener);
    }
}
