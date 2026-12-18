package com.hopebridge.controller.core;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.service.core.LookupService;
import com.hopebridge.view.core.LookupModulePanel;

import javax.swing.JOptionPane;

/** CRUD for the lookup tables (admin only; MainFrame only adds this tab for the admin). */
public class LookupController {
    private final LookupModulePanel view;
    private final LookupService lookupService;

    public LookupController(LookupModulePanel view, LookupService lookupService) {
        this.view = view;
        this.lookupService = lookupService;
        view.addTypeChangeListener(event -> {
            view.clearForm();
            reload();
        });
        view.addRefreshListener(event -> reload());
        view.addRowSelectionListener(event -> showSelected());
        view.addNewListener(event -> view.clearForm());
        view.addSaveListener(event -> handleSave());
        view.addDeleteListener(event -> handleDelete());
        reload();
    }

    private void reload() {
        try {
            view.setItems(lookupService.listAll(view.getSelectedType()));
        } catch (RuntimeException ex) {
            showError("Could not load the lookup values.");
        }
    }

    private void showSelected() {
        int id = view.getSelectedItemId();
        if (id == 0) {
            return;
        }
        LookupType type = view.getSelectedType();
        lookupService.findById(type, id).ifPresent(view::setForm);
    }

    private void handleSave() {
        LookupType type = view.getSelectedType();
        int id = view.getSelectedItemId();
        try {
            if (id == 0) {
                LookupItem created = lookupService.create(type, view.getNameInput(), view.getDescriptionInput());
                if (!view.isActiveSelected()) {
                    created.setActive(false);
                    lookupService.update(type, created);
                }
                id = created.getId();
            } else {
                lookupService.update(type, new LookupItem(id, view.getNameInput(), view.getDescriptionInput(),
                        view.isActiveSelected()));
            }
            reload();
            view.selectItem(id);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(view, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            showError("Could not save the value. Please try again.");
        }
    }

    private void handleDelete() {
        LookupType type = view.getSelectedType();
        int id = view.getSelectedItemId();
        if (id == 0) {
            JOptionPane.showMessageDialog(view, "Select a value to delete first.", "Delete",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(view,
                "Delete this " + type.getLabel() + "?", "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            boolean deleted = lookupService.delete(type, id);
            view.clearForm();
            reload();
            if (!deleted) {
                JOptionPane.showMessageDialog(view, "This value is in use, so it was deactivated instead.",
                        "Delete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (RuntimeException ex) {
            showError("Could not delete the value. Please try again.");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(view, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
