package com.cricauction.modules.careerstats.repository;

import com.cricauction.modules.careerstats.entity.PlayerMvpPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerMvpPointRepository extends JpaRepository<PlayerMvpPoint, Long> {

    @Query("SELECT COALESCE(SUM(p.totalPoints), 0) FROM PlayerMvpPoint p WHERE p.user.id = :userId")
    int sumTotalPointsByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(p.battingPoints), 0) FROM PlayerMvpPoint p WHERE p.user.id = :userId")
    int sumBattingPointsByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(p.bowlingPoints), 0) FROM PlayerMvpPoint p WHERE p.user.id = :userId")
    int sumBowlingPointsByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(p.fieldingPoints), 0) FROM PlayerMvpPoint p WHERE p.user.id = :userId")
    int sumFieldingPointsByUserId(@Param("userId") Long userId);
}
