package org.yassine.usersservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.yassine.usersservice.service.AuthService;
import org.yassine.usersservice.web.dto.AuthResponse;
import org.yassine.usersservice.web.dto.LoginRequest;
import org.yassine.usersservice.web.dto.RegisterRequest;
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
}