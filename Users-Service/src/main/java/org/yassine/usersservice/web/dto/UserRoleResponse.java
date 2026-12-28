package org.yassine.usersservice.web.dto;

import org.yassine.usersservice.enums.Role;

public record UserRoleResponse(Long id, Role role, boolean active) {
}
