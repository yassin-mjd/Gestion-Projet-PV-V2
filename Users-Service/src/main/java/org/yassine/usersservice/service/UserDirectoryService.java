package org.yassine.usersservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.usersservice.enums.Role;
import org.yassine.usersservice.repository.UserRepository;

@Service
public class UserDirectoryService {

    private final UserRepository repository;

    public UserDirectoryService(UserRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Role findRole(Long id) {
        return repository.findById(id)
                .map(user -> user.getRole())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));
    }
}
