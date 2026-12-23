package com.cricauction.modules.matchsetup.repository;

import com.cricauction.modules.matchsetup.entity.MatchGuestPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchGuestPlayerRepository extends JpaRepository<MatchGuestPlayer, Long> {
    Optional<MatchGuestPlayer> findByGuestId(String guestId);
    List<MatchGuestPlayer> findByMatchIdAndTeamId(Long matchId, Long teamId);
    List<MatchGuestPlayer> findByMatchId(Long matchId);
}
