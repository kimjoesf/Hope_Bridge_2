package com.hopebridge.shared;

import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserGateway {
    Optional<User> findById(int userId);

    List<User> findActiveByIds(Collection<Integer> userIds);

    List<User> findActiveByRole(Role role);

    List<User> findAllActiveUsers();

    List<User> listAllUsers();

    int countUsers();

    void setUserActive(int userId, boolean active);
}
