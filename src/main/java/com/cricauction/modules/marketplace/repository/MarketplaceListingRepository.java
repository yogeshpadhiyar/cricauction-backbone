package com.cricauction.modules.marketplace.repository;

import com.cricauction.modules.marketplace.entity.MarketplaceListing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface MarketplaceListingRepository extends JpaRepository<MarketplaceListing, Long> {

    Optional<MarketplaceListing> findByPublicId(String publicId);

    @Query("SELECT l FROM MarketplaceListing l WHERE l.publicId = :identifier OR CAST(l.id AS string) = :identifier")
    Optional<MarketplaceListing> findByIdentifier(@Param("identifier") String identifier);

    @Query(value = "SELECT * FROM marketplace_listings l WHERE " +
           "(CAST(:category AS text) IS NULL OR UPPER(l.category) = UPPER(CAST(:category AS text))) AND " +
           "(CAST(:city AS text) IS NULL OR LOWER(l.city) = LOWER(CAST(:city AS text))) AND " +
           "(CAST(:condition AS text) IS NULL OR UPPER(l.condition) = UPPER(CAST(:condition AS text))) AND " +
           "(:minPrice IS NULL OR l.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR l.price <= :maxPrice) AND " +
           "l.status = 'ACTIVE'",
           countQuery = "SELECT count(*) FROM marketplace_listings l WHERE " +
           "(CAST(:category AS text) IS NULL OR UPPER(l.category) = UPPER(CAST(:category AS text))) AND " +
           "(CAST(:city AS text) IS NULL OR LOWER(l.city) = LOWER(CAST(:city AS text))) AND " +
           "(CAST(:condition AS text) IS NULL OR UPPER(l.condition) = UPPER(CAST(:condition AS text))) AND " +
           "(:minPrice IS NULL OR l.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR l.price <= :maxPrice) AND " +
           "l.status = 'ACTIVE'",
           nativeQuery = true)
    Page<MarketplaceListing> searchListings(
            @Param("category") String category,
            @Param("city") String city,
            @Param("condition") String condition,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable
    );

    Page<MarketplaceListing> findBySellerIdAndStatusOrderByCreatedAtDesc(Long sellerId, String status, Pageable pageable);

    Page<MarketplaceListing> findBySellerIdOrderByCreatedAtDesc(Long sellerId, Pageable pageable);

    long countBySellerIdAndStatus(Long sellerId, String status);

    @Modifying
    @Query("UPDATE MarketplaceListing l SET l.viewsCount = l.viewsCount + 1 WHERE l.id = :id")
    int incrementViewsCount(@Param("id") Long id);
}
