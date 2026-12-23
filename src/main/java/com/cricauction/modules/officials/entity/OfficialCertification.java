package com.cricauction.modules.officials.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.officials.entity.enums.OfficialType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "official_certifications",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_official_user_type", columnNames = {"user_id", "official_type"})
        },
        indexes = {
                @Index(name = "idx_official_cert_type_city", columnList = "official_type, city")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfficialCertification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "official_type", nullable = false, length = 30)
    private OfficialType officialType;

    @Column(name = "association_name", nullable = false, length = 150)
    private String associationName;

    @Column(name = "certification_level", nullable = false, length = 50)
    private String certificationLevel;

    @Column(name = "license_number", nullable = false, length = 100)
    private String licenseNumber;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private Boolean isVerified = true;

    @Column(name = "city", length = 100)
    private String city;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
