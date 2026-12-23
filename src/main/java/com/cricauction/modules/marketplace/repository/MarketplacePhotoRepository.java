package com.cricauction.modules.marketplace.repository;

import com.cricauction.modules.marketplace.entity.MarketplacePhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarketplacePhotoRepository extends JpaRepository<MarketplacePhoto, Long> {
    List<MarketplacePhoto> findByListingIdOrderByDisplayOrderAsc(Long listingId);
}
