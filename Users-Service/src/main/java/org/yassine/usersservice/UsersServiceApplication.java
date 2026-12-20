package org.yassine.usersservice;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;
import org.yassine.usersservice.repository.UserRepository;

@SpringBootApplication
public class UsersServiceApplication {

    public static void main(String[] args) {

        SpringApplication.run(UsersServiceApplication.class, args);
    }

}
