package com.cricauction.modules.marketplace.repository;

import com.cricauction.modules.marketplace.entity.MarketplaceSavedItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarketplaceSavedItemRepository extends JpaRepository<MarketplaceSavedItem, Long> {

    boolean existsByUserIdAndListingId(Long userId, Long listingId);

    @Modifying
    @Query("DELETE FROM MarketplaceSavedItem s WHERE s.user.id = :userId AND s.listing.id = :listingId")
    int deleteByUserAndListing(@Param("userId") Long userId, @Param("listingId") Long listingId);

    @Query("SELECT s FROM MarketplaceSavedItem s JOIN FETCH s.listing l WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<MarketplaceSavedItem> findByUserIdWithListing(@Param("userId") Long userId);
}
