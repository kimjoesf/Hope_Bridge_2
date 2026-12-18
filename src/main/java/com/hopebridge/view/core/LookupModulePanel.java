package com.hopebridge.view.core;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.core.LookupType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.List;

/** Admin screen for the lookup tables: pick a type, see all its values, and add/edit/delete them. */
public class LookupModulePanel extends JPanel {
    private static final int ID_COLUMN = 0;

    private final JComboBox<LookupType> typeCombo = new JComboBox<>(LookupType.values());
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField nameField = new JTextField(24);
    private final JTextField descriptionField = new JTextField(36);
    private final JCheckBox activeCheckBox = new JCheckBox("Active", true);
    private final JLabel formTitle = new JLabel("New value");
    private final JButton newButton = new JButton("New");
    private final JButton saveButton = new JButton("Save");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton refreshButton = new JButton("Refresh");

    public LookupModulePanel() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        typeCombo.setRenderer(new LabelRenderer<LookupType>(LookupType::getLabel));

        tableModel = new DefaultTableModel(new String[]{"ID", "Name", "Description", "Active"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 3 ? Boolean.class : column == ID_COLUMN ? Integer.class : String.class;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(3).setMaxWidth(70);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Lookup table:"));
        top.add(typeCombo);
        top.add(refreshButton);
        add(top, BorderLayout.NORTH);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.SOUTH);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Edit value"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        form.add(formTitle, gbc);
        gbc.gridwidth = 1;
        gbc.gridy = 1;
        form.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1;
        form.add(nameField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        form.add(descriptionField, gbc);
        gbc.gridy = 3;
        form.add(activeCheckBox, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(newButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        gbc.gridy = 4;
        form.add(buttons, gbc);
        return form;
    }

    public LookupType getSelectedType() {
        return (LookupType) typeCombo.getSelectedItem();
    }

    public void setItems(List<LookupItem> items) {
        tableModel.setRowCount(0);
        for (LookupItem item : items) {
            tableModel.addRow(new Object[]{item.getId(), item.getName(), item.getDescription(), item.isActive()});
        }
    }

    /** Id of the selected table row, or 0 if no row is selected. */
    public int getSelectedItemId() {
        int row = table.getSelectedRow();
        return row < 0 ? 0 : (Integer) tableModel.getValueAt(table.convertRowIndexToModel(row), ID_COLUMN);
    }

    public void selectItem(int id) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if ((Integer) tableModel.getValueAt(row, ID_COLUMN) == id) {
                int viewRow = table.convertRowIndexToView(row);
                table.setRowSelectionInterval(viewRow, viewRow);
                table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                return;
            }
        }
    }

    public String getNameInput() {
        return nameField.getText().trim();
    }

    public String getDescriptionInput() {
        return descriptionField.getText().trim();
    }

    public boolean isActiveSelected() {
        return activeCheckBox.isSelected();
    }

    /** Fills the form with an existing value. */
    public void setForm(LookupItem item) {
        formTitle.setText("Editing #" + item.getId());
        nameField.setText(item.getName());
        descriptionField.setText(item.getDescription() == null ? "" : item.getDescription());
        activeCheckBox.setSelected(item.isActive());
    }

    /** Empties the form for a new value and clears the table selection. */
    public void clearForm() {
        table.clearSelection();
        formTitle.setText("New value");
        nameField.setText("");
        descriptionField.setText("");
        activeCheckBox.setSelected(true);
        nameField.requestFocusInWindow();
    }

    public void addTypeChangeListener(ActionListener listener) {
        typeCombo.addActionListener(listener);
    }

    public void addRowSelectionListener(ListSelectionListener listener) {
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                listener.valueChanged(event);
            }
        });
    }

    public void addNewListener(ActionListener listener) {
        newButton.addActionListener(listener);
    }

    public void addSaveListener(ActionListener listener) {
        saveButton.addActionListener(listener);
    }

    public void addDeleteListener(ActionListener listener) {
        deleteButton.addActionListener(listener);
    }

    public void addRefreshListener(ActionListener listener) {
        refreshButton.addActionListener(listener);
    }
}
