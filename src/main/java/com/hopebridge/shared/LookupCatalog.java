package com.hopebridge.shared;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.core.LookupType;

import java.util.List;
import java.util.Optional;

public interface LookupCatalog {
    List<LookupItem> getActiveItems(LookupType type);

    Optional<LookupItem> findById(LookupType type, int id);
}
