package org.yassine.usersservice.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;
import org.yassine.usersservice.repository.UserRepository;
import org.yassine.usersservice.web.dto.CreateManagedUserRequest;
import org.yassine.usersservice.web.dto.UserResponse;

import java.util.List;
import java.util.Locale;

@Service
@Validated
@Transactional
public class UserDirectoryService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserDirectoryService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return repository.findAllByOrderByNameAsc()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(@NotNull @Positive Long id) {
        return UserResponse.from(getUser(id));
    }

    public UserResponse create(@NotNull @Valid CreateManagedUserRequest command) {
        String email = command.email().trim().toLowerCase(Locale.ROOT);
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette adresse e-mail est déjà utilisée."
            );
        }
        String phoneNumber = clean(command.phoneNumber());
        if (phoneNumber != null && repository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce numéro de téléphone est déjà utilisé."
            );
        }

        User user = new User();
        user.setName(command.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setPhoneNumber(phoneNumber);
        user.setRole(command.role());
        user.setActive(true);
        return UserResponse.from(repository.save(user));
    }

    public UserResponse changeRole(@NotNull @Positive Long id, @NotNull Role role) {
        User user = getUser(id);
        if (user.isActive()
                && user.getRole() == Role.ADMIN
                && role != Role.ADMIN
                && repository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le dernier administrateur actif ne peut pas perdre son rôle."
            );
        }
        user.setRole(role);
        return UserResponse.from(repository.save(user));
    }

    public UserResponse changeActive(@NotNull @Positive Long id, boolean active) {
        User user = getUser(id);
        if (!active
                && user.isActive()
                && user.getRole() == Role.ADMIN
                && repository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le dernier administrateur actif ne peut pas être désactivé."
            );
        }
        user.setActive(active);
        return UserResponse.from(repository.save(user));
    }

    @Transactional(readOnly = true)
    public Role findRole(Long id) {
        return getUser(id).getRole();
    }

    private User getUser(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
