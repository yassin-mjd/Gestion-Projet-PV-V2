package org.yassine.usersservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumberAndIdNot(String phoneNumber, Long id);

    List<User> findAllByOrderByNameAsc();

    long countByRoleAndActiveTrue(Role role);
}
