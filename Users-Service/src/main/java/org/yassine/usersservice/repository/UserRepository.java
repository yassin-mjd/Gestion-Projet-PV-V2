package org.yassine.usersservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.usersservice.entities.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}