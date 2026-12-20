package org.yassine.usersservice.web.dto;

import jakarta.validation.constraints.NotNull;

public record ChangeUserActiveRequest(@NotNull Boolean active) {
}
