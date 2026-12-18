package com.hopebridge.view.core;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import java.awt.Component;
import java.util.function.Function;

/** Combo box renderer that shows a readable label (for example Role.getLabel()) instead of the enum name. */
public class LabelRenderer<T> extends DefaultListCellRenderer {
    private final Function<T, String> labelOf;

    public LabelRenderer(Function<T, String> labelOf) {
        this.labelOf = labelOf;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                  boolean isSelected, boolean cellHasFocus) {
        String text = value == null ? "" : labelOf.apply((T) value);
        return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
    }
}
