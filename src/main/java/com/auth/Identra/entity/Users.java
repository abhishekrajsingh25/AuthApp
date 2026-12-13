package com.auth.Identra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.*;

@Setter
@Getter
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_users_username",
                        columnNames = "username"
                ),
                @UniqueConstraint(
                        name = "uk_users_email",
                        columnNames = "email"
                )
        }
)
public class Users extends BaseAuditEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(updatable = false, nullable = false)
    private String username;

    @Column(updatable = false, nullable = false)
    private String email;

    @ColumnDefault("false")
    @Column(nullable = false)
    private Boolean emailVerified = false;

    @ColumnDefault("false")
    @Column(nullable = false)
    private Boolean deletedFlag = false;

    @OneToOne(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private UserProfile userProfile;

    @OneToOne(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private UserCredentials userCredentials;

    @OneToMany(
            mappedBy = "user",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE},
            fetch = FetchType.LAZY
    )
    private List<PasswordHistory> passwordHistory = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Roles> roles = new HashSet<>();

    @OneToMany(
            mappedBy = "user",
            fetch = FetchType.LAZY
    )
    private Set<UserSessions> sessions = new HashSet<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<EmailVerificationTokens> emailVerificationTokens = new ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<OtpChallenges> otpChallenges = new ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<PasswordResetTokens> passwordResetTokens = new ArrayList<>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();

        for (Roles role : roles) {
            //Add role authority
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getRole()));

            // Add permissions belonging to this role
            for (Permissions permission : role.getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(permission.getPermissionKey()));
            }
        }

        return authorities;
    }

    @Override
    public String getPassword() {
        return userCredentials != null
                ? userCredentials.getPasswordHash()
                : null;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (userCredentials == null) {
            return false;
        }

        return userCredentials.getLockedUntil() == null || !userCredentials.getLockedUntil().isAfter(Instant.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(emailVerified);
    }

    @Override
    public boolean isAccountNonExpired() {
        return !Boolean.TRUE.equals(deletedFlag);
    }

    public void setProfile(UserProfile profile) {
        this.userProfile = profile;

        if (profile != null) {
            profile.setUser(this);
        }
    }

    public void setCredentials(UserCredentials credentials) {
        this.userCredentials = credentials;

        if (credentials != null) {
            credentials.setUser(this);
        }
    }

    public void addRole(Roles role) {
        this.roles.add(role);
        role.getUsers().add(this);
    }

    public void removeRole(Roles role) {
        this.roles.remove(role);
        role.getUsers().remove(this);
    }

    public void addSession(UserSessions session) {
        sessions.add(session);
        session.setUser(this);
    }

    public void addPasswordHistory(PasswordHistory history) {
        passwordHistory.add(history);
        history.setUser(this);
    }

//    public void removeSession(UserSessions session) {
//        sessions.remove(session);
//        session.setUser(null);
//    }
}
