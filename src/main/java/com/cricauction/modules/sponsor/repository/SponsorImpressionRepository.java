package com.cricauction.modules.sponsor.repository;

import com.cricauction.modules.sponsor.entity.SponsorImpression;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SponsorImpressionRepository extends JpaRepository<SponsorImpression, Long> {
    long countBySponsorIdAndEventType(Long sponsorId, String eventType);

    @Query("SELECT COUNT(DISTINCT i.userId) FROM SponsorImpression i WHERE i.sponsor.id = :sponsorId AND i.userId IS NOT NULL")
    long countUniqueUsersBySponsorId(@Param("sponsorId") Long sponsorId);
}
