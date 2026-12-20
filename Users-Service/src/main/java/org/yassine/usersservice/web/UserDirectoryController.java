package org.yassine.usersservice.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.usersservice.service.UserDirectoryService;
import org.yassine.usersservice.web.dto.UserRoleResponse;

@RestController
@RequestMapping("/api/users")
public class UserDirectoryController {

    private final UserDirectoryService userDirectoryService;

    public UserDirectoryController(UserDirectoryService userDirectoryService) {
        this.userDirectoryService = userDirectoryService;
    }

    @GetMapping("/{id}/role")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public UserRoleResponse findRole(@PathVariable Long id) {
        return new UserRoleResponse(id, userDirectoryService.findRole(id));
    }
}
