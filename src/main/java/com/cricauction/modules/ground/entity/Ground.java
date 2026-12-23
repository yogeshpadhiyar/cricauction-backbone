package com.cricauction.modules.ground.entity;

import com.cricauction.modules.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grounds", indexes = {
        @Index(name = "idx_grounds_owner", columnList = "owner_id"),
        @Index(name = "idx_grounds_city", columnList = "city"),
        @Index(name = "idx_grounds_status", columnList = "status"),
        @Index(name = "idx_grounds_rating", columnList = "rating DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ground {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(precision = 10, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 6)
    private BigDecimal longitude;

    @Column(name = "pitch_types", nullable = false, columnDefinition = "TEXT")
    private String pitchTypes;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String facilities;

    @Column(name = "pitch_count", nullable = false)
    private Integer pitchCount;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "contact_name", length = 100)
    private String contactName;

    @Column(name = "contact_mobile", length = 20)
    private String contactMobile;

    @Column(name = "price_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @Column(name = "available_formats", nullable = false, columnDefinition = "TEXT")
    private String availableFormats;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "reviews_count", nullable = false)
    private Integer reviewsCount;

    @Column(nullable = false, length = 30)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "ground", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<GroundPhoto> photos = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "ground", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt DESC")
    private List<GroundReview> reviews = new ArrayList<>();
}
