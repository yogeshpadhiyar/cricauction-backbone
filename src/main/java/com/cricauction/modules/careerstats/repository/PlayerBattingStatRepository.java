package com.cricauction.modules.careerstats.repository;

import com.cricauction.modules.careerstats.entity.PlayerBattingStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerBattingStatRepository extends JpaRepository<PlayerBattingStat, Long> {
    Optional<PlayerBattingStat> findByUserIdAndFormatAndPeriod(Long userId, String format, String period);
}
