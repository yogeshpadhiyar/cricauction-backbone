package com.cricauction.modules.ground.repository;

import com.cricauction.modules.ground.entity.GroundReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface GroundReviewRepository extends JpaRepository<GroundReview, Long> {

    Optional<GroundReview> findByPublicId(String publicId);

    Page<GroundReview> findByGroundIdOrderByCreatedAtDesc(Long groundId, Pageable pageable);

    @Query("SELECT COUNT(r) FROM GroundReview r WHERE r.ground.id = :groundId")
    long countByGroundId(@Param("groundId") Long groundId);

    @Query("SELECT AVG(r.rating) FROM GroundReview r WHERE r.ground.id = :groundId")
    Double calculateAverageRating(@Param("groundId") Long groundId);
}
