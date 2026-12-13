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
        name = "roles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_roles_role",
                        columnNames = "role"
                )
        }
)
public class Roles {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    //USER, ADMIN, SUPPORT
    //We will add later using Flyway
    @Column(nullable = false)
    private String role;

    private String description;

    @ManyToMany(mappedBy = "roles")
    private Set<Users> users = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "role_permissions",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"),
            uniqueConstraints = {
                    @UniqueConstraint(
                            name = "uk_role_permissions",
                            columnNames = {"role_id", "permission_id"}
                    )
            },
            indexes = {
                    @Index(
                            name = "idx_role_permissions_permission_id",
                            columnList = "permission_id"
                    )
            }
    )
    private Set<Permissions> permissions = new HashSet<>();
}
