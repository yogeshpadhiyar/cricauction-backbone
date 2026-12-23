package com.cricauction.modules.marketplace.entity;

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
@Table(name = "marketplace_listings", indexes = {
        @Index(name = "idx_marketplace_listings_seller", columnList = "seller_id"),
        @Index(name = "idx_marketplace_listings_category", columnList = "category"),
        @Index(name = "idx_marketplace_listings_city", columnList = "city"),
        @Index(name = "idx_marketplace_listings_status", columnList = "status"),
        @Index(name = "idx_marketplace_listings_price", columnList = "price"),
        @Index(name = "idx_marketplace_listings_created", columnList = "created_at DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketplaceListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(length = 100)
    private String brand;

    @Column(nullable = false, length = 50)
    private String condition;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "is_negotiable", nullable = false)
    private Boolean isNegotiable;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(name = "contact_preference", nullable = false, length = 50)
    private String contactPreference;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "views_count", nullable = false)
    private Integer viewsCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "listing", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<MarketplacePhoto> photos = new ArrayList<>();
}
