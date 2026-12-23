package com.cricauction.modules.scoring.repository;

import com.cricauction.modules.scoring.entity.MatchDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchDeliveryRepository extends JpaRepository<MatchDelivery, Long> {

    Optional<MatchDelivery> findByPublicId(String publicId);

    @Query("SELECT d FROM MatchDelivery d WHERE d.match.id = :matchId AND d.inningsNumber = :innings AND d.isUndone = false ORDER BY d.id DESC")
    List<MatchDelivery> findActiveDeliveriesByInningsDesc(@Param("matchId") Long matchId, @Param("innings") Integer innings);

    @Query("SELECT d FROM MatchDelivery d WHERE d.match.id = :matchId AND d.inningsNumber = :innings AND d.isUndone = false ORDER BY d.id ASC")
    List<MatchDelivery> findActiveDeliveriesByInningsAsc(@Param("matchId") Long matchId, @Param("innings") Integer innings);

    @Query("SELECT d FROM MatchDelivery d WHERE d.match.id = :matchId AND d.inningsNumber = :innings AND d.overNumber = :overNum AND d.isUndone = false ORDER BY d.ballNumberInOver ASC")
    List<MatchDelivery> findDeliveriesInOver(@Param("matchId") Long matchId, @Param("innings") Integer innings, @Param("overNum") Integer overNum);

    @Query(value = "SELECT * FROM match_deliveries WHERE match_id = :matchId AND is_undone = false ORDER BY id DESC LIMIT 1", nativeQuery = true)
    Optional<MatchDelivery> findLastActiveDelivery(@Param("matchId") Long matchId);

    long countByMatchIdAndInningsNumberAndIsUndoneFalse(Long matchId, Integer inningsNumber);
}
