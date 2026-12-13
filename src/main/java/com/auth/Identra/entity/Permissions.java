package com.auth.Identra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(
        name = "permissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_permissions_key",
                        columnNames = "permission_key"
                )
        }
)
public class Permissions {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    //USER_READ, USER_UPDATE, USER_DELETE, SESSION_REVOKE. ROLE_ASSIGN, ADMIN_DASHBOARD
    //We will add later using Flyway
    @Column(nullable = false)
    private String permissionKey;

    private String description;

    @ManyToMany(mappedBy = "permissions")
    private Set<Roles> roles = new HashSet<>();
}
