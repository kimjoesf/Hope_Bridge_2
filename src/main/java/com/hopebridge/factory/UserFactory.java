package com.hopebridge.factory;

import com.hopebridge.model.core.AdminUser;
import com.hopebridge.model.core.BeneficiaryUser;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.DonorUser;
import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;
import com.hopebridge.model.core.VolunteerUser;

import java.time.LocalDateTime;
import java.util.Objects;

public final class UserFactory {

    public User createUser(Role role) {
        Objects.requireNonNull(role, "role must not be null");
        return switch (role) {
            case ADMIN -> new AdminUser();
            case DONOR -> new DonorUser();
            case VOLUNTEER -> new VolunteerUser();
            case BENEFICIARY -> new BeneficiaryUser();
        };
    }

    public User createUser(int id,
                           String fullName,
                           String email,
                           String passwordHash,
                           Role role,
                           String phone,
                           CommunicationChannel preferredChannel,
                           boolean active,
                           LocalDateTime createdAt) {
        User user = createUser(role);
        user.setId(id);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setPhone(phone);
        user.setPreferredChannel(preferredChannel);
        user.setActive(active);
        user.setCreatedAt(createdAt);
        return user;
    }
}
