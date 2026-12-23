package com.cricauction.modules.scoring.repository;

import com.cricauction.modules.scoring.entity.MatchPartnership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchPartnershipRepository extends JpaRepository<MatchPartnership, Long> {

    Optional<MatchPartnership> findByMatchIdAndInningsNumberAndIsActiveTrue(Long matchId, Integer inningsNumber);

    @Query("SELECT p FROM MatchPartnership p WHERE p.match.id = :matchId AND p.inningsNumber = :innings ORDER BY p.wicketNumber ASC")
    List<MatchPartnership> findByMatchIdAndInningsNumberOrderByWicketNumberAsc(@Param("matchId") Long matchId, @Param("innings") Integer innings);
}
