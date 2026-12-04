package com.hopebridge.shared;

import com.hopebridge.model.core.SystemModule;

public interface ModuleSettings {
    boolean isEnabled(SystemModule module);

    void setEnabled(SystemModule module, boolean enabled);
}
