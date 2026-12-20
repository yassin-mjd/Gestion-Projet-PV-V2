package org.yassine.usersservice.web.dto;

import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        String phoneNumber,
        Role role,
        boolean active
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.isActive()
        );
    }
}
