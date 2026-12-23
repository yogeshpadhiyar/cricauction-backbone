package com.cricauction.modules.whitelabel.repository;

import com.cricauction.modules.whitelabel.entity.BroadcastOverlayToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BroadcastOverlayTokenRepository extends JpaRepository<BroadcastOverlayToken, Long> {
    Optional<BroadcastOverlayToken> findByMatchId(Long matchId);
    Optional<BroadcastOverlayToken> findByOverlayToken(String overlayToken);
}
