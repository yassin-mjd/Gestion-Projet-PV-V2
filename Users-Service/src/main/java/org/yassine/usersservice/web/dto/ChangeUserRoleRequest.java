package org.yassine.usersservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.usersservice.enums.Role;

public record ChangeUserRoleRequest(@NotNull Role role) {
}
