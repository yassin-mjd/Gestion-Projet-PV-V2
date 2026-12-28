package org.yassine.usersservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import org.yassine.usersservice.service.AuthService;
import org.yassine.usersservice.web.dto.AuthResponse;
import org.yassine.usersservice.web.dto.ChangePasswordRequest;
import org.yassine.usersservice.web.dto.LoginRequest;
import org.yassine.usersservice.web.dto.RegisterRequest;
import org.yassine.usersservice.web.dto.UpdateProfileRequest;
import org.yassine.usersservice.web.dto.UserResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse currentUser(@AuthenticationPrincipal Jwt jwt) {
        return authService.currentUser(userId(jwt));
    }

    @PutMapping("/me")
    public UserResponse updateProfile(
            @Valid @RequestBody UpdateProfileRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return authService.updateProfile(userId(jwt), command);
    }

    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @Valid @RequestBody ChangePasswordRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        authService.changePassword(userId(jwt), command);
    }

    private Long userId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "L'identifiant utilisateur dans le jeton est invalide."
            );
        }
    }
}
