package com.auth.Identra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(
        name = "plan_entitlements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_plan_entitlement",
                        columnNames = {"plan_id", "entitlement_key"}
                )
        }
)
public class PlanEntitlements {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlans plan;

    @Column(name = "entitlement_key", nullable = false, length = 100)
    private String entitlementKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "entitlement_value",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private Map<String, Object> entitlementValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
