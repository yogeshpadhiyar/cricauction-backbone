package com.cricauction.modules.whitelabel.repository;

import com.cricauction.modules.whitelabel.entity.WhiteLabelConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WhiteLabelConfigRepository extends JpaRepository<WhiteLabelConfig, Long> {
    Optional<WhiteLabelConfig> findByTournamentId(Long tournamentId);
}
