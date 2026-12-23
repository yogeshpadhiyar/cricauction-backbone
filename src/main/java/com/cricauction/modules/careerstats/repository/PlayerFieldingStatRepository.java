package com.cricauction.modules.careerstats.repository;

import com.cricauction.modules.careerstats.entity.PlayerFieldingStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerFieldingStatRepository extends JpaRepository<PlayerFieldingStat, Long> {
    Optional<PlayerFieldingStat> findByUserId(Long userId);
}
