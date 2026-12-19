package org.yassine.usersservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.usersservice.entities.User;

public interface UserRepository extends JpaRepository<User,Long> {

}
