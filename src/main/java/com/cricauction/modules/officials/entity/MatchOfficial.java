package com.cricauction.modules.officials.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.officials.entity.enums.OfficialRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "match_officials",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_match_official_role", columnNames = {"match_id", "role"})
        },
        indexes = {
                @Index(name = "idx_match_officials_user", columnList = "official_user_id"),
                @Index(name = "idx_match_officials_match", columnList = "match_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchOfficial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "official_user_id", nullable = false)
    private User officialUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private OfficialRole role;

    @Column(name = "is_checked_in", nullable = false)
    @Builder.Default
    private Boolean isCheckedIn = false;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "check_in_latitude")
    private Double checkInLatitude;

    @Column(name = "check_in_longitude")
    private Double checkInLongitude;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
