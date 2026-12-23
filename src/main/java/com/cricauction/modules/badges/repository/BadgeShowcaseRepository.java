package com.cricauction.modules.badges.repository;

import com.cricauction.modules.badges.entity.BadgeShowcase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BadgeShowcaseRepository extends JpaRepository<BadgeShowcase, Long> {

    @Query("SELECT bs FROM BadgeShowcase bs JOIN FETCH bs.badge WHERE bs.user.id = :userId ORDER BY bs.displayOrder ASC")
    List<BadgeShowcase> findByUserIdOrderByDisplayOrderAsc(@Param("userId") Long userId);

    void deleteByUserId(Long userId);
}
