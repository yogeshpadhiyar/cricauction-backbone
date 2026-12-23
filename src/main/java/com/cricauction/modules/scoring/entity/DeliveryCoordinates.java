package com.cricauction.modules.scoring.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "delivery_coordinates",
        indexes = {
                @Index(name = "idx_delivery_coordinates_delivery", columnList = "delivery_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryCoordinates {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_id", nullable = false, unique = true)
    private MatchDelivery delivery;

    @Column(name = "wagon_wheel_angle_degrees")
    private Double wagonWheelAngleDegrees;

    @Column(name = "wagon_wheel_zone", length = 30)
    private String wagonWheelZone;

    @Column(name = "wagon_wheel_distance_meters")
    private Double wagonWheelDistanceMeters;

    @Column(name = "pitch_map_x")
    private Double pitchMapX;

    @Column(name = "pitch_map_y")
    private Double pitchMapY;

    @Column(name = "pitch_length", length = 30)
    private String pitchLength;

    @Column(name = "pitch_line", length = 30)
    private String pitchLine;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
