package org.yassine.usersservice.entities;

import jakarta.persistence.*;
import lombok.*;
import org.yassine.usersservice.enums.Role;
@Entity@NoArgsConstructor@AllArgsConstructor@Getter @Setter
@Builder
@Table(name = "users")
public class User {
    @Id@GeneratedValue(strategy = GenerationType.AUTO)
    private Long Id;
    private String Name;
    @Column(unique = true)
    private String Email;
    private String Password;
    private int PhoneNumber;
    @Enumerated(EnumType.STRING)
    private Role Role;
}
