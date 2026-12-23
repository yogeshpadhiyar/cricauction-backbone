package com.cricauction.modules.subscription.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "user_subscriptions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_user_subscriptions_user", columnNames = {"user_id"})
        },
        indexes = {
                @Index(name = "idx_user_subscriptions_valid", columnList = "user_id, is_pro, valid_until")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", referencedColumnName = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", referencedColumnName = "order_id")
    private SubscriptionPaymentOrder order;

    @Column(name = "payment_id", length = 100)
    private String paymentId;

    @Column(name = "gateway", nullable = false, length = 50)
    @Builder.Default
    private String gateway = "RAZORPAY";

    @Column(name = "is_pro", nullable = false)
    @Builder.Default
    private Boolean isPro = true;

    @Column(name = "auto_renew", nullable = false)
    @Builder.Default
    private Boolean autoRenew = true;

    @Column(name = "valid_until", nullable = false)
    private Instant validUntil;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
