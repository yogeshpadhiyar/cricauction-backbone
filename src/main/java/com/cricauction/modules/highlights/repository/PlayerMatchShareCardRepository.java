package com.cricauction.modules.highlights.repository;

import com.cricauction.modules.highlights.entity.PlayerMatchShareCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerMatchShareCardRepository extends JpaRepository<PlayerMatchShareCard, Long> {

    @Query("SELECT c FROM PlayerMatchShareCard c WHERE c.user.id = :userId AND " +
           "(c.match.id = :matchId OR c.match.publicId = :matchIdentifier)")
    Optional<PlayerMatchShareCard> findByUserIdAndMatchIdentifier(
            @Param("userId") Long userId,
            @Param("matchIdentifier") String matchIdentifier,
            @Param("matchId") Long matchId
    );
}
