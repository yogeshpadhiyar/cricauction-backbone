package com.cricauction.modules.rainanddls.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "super_over_deliveries",
        indexes = {
                @Index(name = "idx_super_over_deliveries", columnList = "super_over_id, innings_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SuperOverDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "super_over_id", nullable = false)
    private SuperOverInnings superOver;

    @Column(name = "innings_number", nullable = false)
    @Builder.Default
    private Integer inningsNumber = 1;

    @Column(name = "ball_number", nullable = false)
    private Integer ballNumber;

    @Column(name = "bowler_id", nullable = false, length = 50)
    private String bowlerId;

    @Column(name = "striker_id", nullable = false, length = 50)
    private String strikerId;

    @Column(name = "non_striker_id", nullable = false, length = 50)
    private String nonStrikerId;

    @Column(name = "runs_off_bat", nullable = false)
    @Builder.Default
    private Integer runsOffBat = 0;

    @Column(name = "extra_type", length = 20)
    private String extraType;

    @Column(name = "extra_runs", nullable = false)
    @Builder.Default
    private Integer extraRuns = 0;

    @Column(name = "total_runs", nullable = false)
    @Builder.Default
    private Integer totalRuns = 0;

    @Column(name = "is_wicket", nullable = false)
    @Builder.Default
    private Boolean isWicket = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
