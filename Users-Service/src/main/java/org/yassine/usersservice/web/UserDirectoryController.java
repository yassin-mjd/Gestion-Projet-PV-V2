package org.yassine.usersservice.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import jakarta.validation.Valid;
import org.yassine.usersservice.web.dto.ChangeUserActiveRequest;
import org.yassine.usersservice.web.dto.ChangeUserRoleRequest;
import org.yassine.usersservice.web.dto.CreateManagedUserRequest;
import org.yassine.usersservice.web.dto.UserResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.usersservice.service.UserDirectoryService;
import org.yassine.usersservice.web.dto.UserRoleResponse;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserDirectoryController {

    private final UserDirectoryService userDirectoryService;

    public UserDirectoryController(UserDirectoryService userDirectoryService) {
        this.userDirectoryService = userDirectoryService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_USER_MANAGE')")
    public List<UserResponse> findAll() {
        return userDirectoryService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_USER_MANAGE')")
    public UserResponse findById(@PathVariable Long id) {
        return userDirectoryService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_USER_MANAGE')")
    public UserResponse create(@Valid @RequestBody CreateManagedUserRequest command) {
        return userDirectoryService.create(command);
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasAuthority('PERM_USER_MANAGE')")
    public UserResponse changeRole(
            @PathVariable Long id,
            @Valid @RequestBody ChangeUserRoleRequest command
    ) {
        return userDirectoryService.changeRole(id, command.role());
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('PERM_USER_MANAGE')")
    public UserResponse changeActive(
            @PathVariable Long id,
            @Valid @RequestBody ChangeUserActiveRequest command
    ) {
        return userDirectoryService.changeActive(id, command.active());
    }

    @GetMapping("/{id}/role")
    @PreAuthorize("hasAnyAuthority('PERM_USER_MANAGE', 'PERM_USER_DIRECTORY_READ')")
    public UserRoleResponse findRole(@PathVariable Long id) {
        UserResponse user = userDirectoryService.findById(id);
        return new UserRoleResponse(user.id(), user.role(), user.active());
    }
}
