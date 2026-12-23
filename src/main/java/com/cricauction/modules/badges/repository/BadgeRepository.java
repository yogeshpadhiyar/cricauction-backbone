package com.cricauction.modules.badges.repository;

import com.cricauction.modules.badges.entity.Badge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BadgeRepository extends JpaRepository<Badge, Long> {
    Optional<Badge> findByBadgeId(String badgeId);
    List<Badge> findByCategoryIgnoreCaseOrderByEarnedCountDesc(String category);
    List<Badge> findAllByOrderByEarnedCountDesc();
}
