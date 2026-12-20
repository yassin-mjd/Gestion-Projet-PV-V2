package org.yassine.usersservice.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;
import org.yassine.usersservice.repository.UserRepository;
import org.yassine.usersservice.security.RolePermissions;
import org.yassine.usersservice.web.dto.AuthResponse;
import org.yassine.usersservice.web.dto.ChangePasswordRequest;
import org.yassine.usersservice.web.dto.LoginRequest;
import org.yassine.usersservice.web.dto.RegisterRequest;
import org.yassine.usersservice.web.dto.UpdateProfileRequest;
import org.yassine.usersservice.web.dto.UserResponse;

import com.nimbusds.jose.jwk.RSAKey;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Validated
@Transactional
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final RSAKey rsaKey;
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtEncoder jwtEncoder,
            RSAKey rsaKey,
            UserRepository repository,
            PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.rsaKey = rsaKey;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(@NotNull @Valid RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette adresse e-mail est déjà utilisée."
            );
        }
        String phoneNumber = cleanPhone(request.phoneNumber());
        if (phoneNumber != null && repository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce numéro de téléphone est déjà utilisé."
            );
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhoneNumber(phoneNumber);
        user.setRole(Role.CLIENT);

        return UserResponse.from(repository.save(user));
    }

    public AuthResponse login(@NotNull @Valid LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.password()
                    )
            );
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identifiants invalides."
            );
        }

        User user = repository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Identifiants invalides."
                ));

        Instant now = Instant.now();
        long expiresIn = 1800;

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("users-service")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiresIn))
                .subject(user.getId().toString())
                .claim("roles", List.of(user.getRole().name()))
                .claim("permissions", RolePermissions.forRole(user.getRole()))
                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .keyId(rsaKey.getKeyID())
                .build();

        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();

        return new AuthResponse(
                token,
                "Bearer",
                expiresIn,
                UserResponse.from(user)
        );
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(@NotNull Long userId) {
        return UserResponse.from(getUser(userId));
    }

    public UserResponse updateProfile(
            @NotNull Long userId,
            @NotNull @Valid UpdateProfileRequest command
    ) {
        User user = getUser(userId);
        String phoneNumber = cleanPhone(command.phoneNumber());
        if (phoneNumber != null && repository.existsByPhoneNumberAndIdNot(phoneNumber, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce numéro de téléphone est déjà utilisé."
            );
        }
        user.setName(command.name().trim());
        user.setPhoneNumber(phoneNumber);
        return UserResponse.from(repository.save(user));
    }

    public void changePassword(
            @NotNull Long userId,
            @NotNull @Valid ChangePasswordRequest command
    ) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(command.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le mot de passe actuel est incorrect."
            );
        }
        if (passwordEncoder.matches(command.newPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nouveau mot de passe doit être différent du mot de passe actuel."
            );
        }
        user.setPasswordHash(passwordEncoder.encode(command.newPassword()));
        repository.save(user);
    }

    private User getUser(Long userId) {
        return repository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));
    }

    private String cleanPhone(String phoneNumber) {
        return phoneNumber == null || phoneNumber.isBlank() ? null : phoneNumber.trim();
    }
}
