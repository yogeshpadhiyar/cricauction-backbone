package com.cricauction.modules.discovery.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "search_trending_queries", indexes = {
        @Index(name = "idx_search_trending_count", columnList = "search_count DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SearchTrendingQuery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String query;

    @Column(name = "search_count", nullable = false)
    private Integer searchCount;

    @Column(length = 100)
    private String city;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
