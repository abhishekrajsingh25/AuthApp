package com.auth.Identra.entity;

import com.auth.Identra.entity.enums.Gender;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "user_profiles")
public class UserProfile extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            unique = true
    )
    private Users user;

    @Column(nullable = false, updatable = false)
    private String firstName;

    @Column(nullable = false, updatable = false)
    private String lastName;

    private String profilePicture;

    @Column(nullable = false, updatable = false)
    private String phoneNumber;

    @ColumnDefault("false")
    @Column(nullable = false)
    private Boolean phoneNumberVerified;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Gender gender;

}
