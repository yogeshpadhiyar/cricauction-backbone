package com.cricauction.modules.careerstats.repository;

import com.cricauction.modules.careerstats.entity.PlayerBowlingStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerBowlingStatRepository extends JpaRepository<PlayerBowlingStat, Long> {
    Optional<PlayerBowlingStat> findByUserIdAndFormatAndPeriod(Long userId, String format, String period);
}
