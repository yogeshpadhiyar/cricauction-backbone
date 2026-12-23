package com.cricauction.modules.ground.repository;

import com.cricauction.modules.ground.entity.Ground;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface GroundRepository extends JpaRepository<Ground, Long> {

    Optional<Ground> findByPublicId(String publicId);

    @Query("SELECT g FROM Ground g WHERE g.publicId = :identifier OR CAST(g.id AS string) = :identifier")
    Optional<Ground> findByIdentifier(@Param("identifier") String identifier);

    List<Ground> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    @Query(value = "SELECT * FROM grounds g WHERE " +
           "(CAST(:city AS text) IS NULL OR LOWER(g.city) = LOWER(CAST(:city AS text))) AND " +
           "(CAST(:pitchType AS text) IS NULL OR g.pitch_types ILIKE CONCAT('%', CAST(:pitchType AS text), '%')) AND " +
           "(CAST(:format AS text) IS NULL OR g.available_formats ILIKE CONCAT('%', CAST(:format AS text), '%')) AND " +
           "(CAST(:facility AS text) IS NULL OR g.facilities ILIKE CONCAT('%', CAST(:facility AS text), '%')) AND " +
           "g.status = 'APPROVED'",
           countQuery = "SELECT count(*) FROM grounds g WHERE " +
           "(CAST(:city AS text) IS NULL OR LOWER(g.city) = LOWER(CAST(:city AS text))) AND " +
           "(CAST(:pitchType AS text) IS NULL OR g.pitch_types ILIKE CONCAT('%', CAST(:pitchType AS text), '%')) AND " +
           "(CAST(:format AS text) IS NULL OR g.available_formats ILIKE CONCAT('%', CAST(:format AS text), '%')) AND " +
           "(CAST(:facility AS text) IS NULL OR g.facilities ILIKE CONCAT('%', CAST(:facility AS text), '%')) AND " +
           "g.status = 'APPROVED'",
           nativeQuery = true)
    Page<Ground> searchGrounds(
            @Param("city") String city,
            @Param("pitchType") String pitchType,
            @Param("format") String format,
            @Param("facility") String facility,
            Pageable pageable
    );

    @Modifying
    @Query("UPDATE Ground g SET g.rating = :rating, g.reviewsCount = :reviewsCount, g.updatedAt = :now WHERE g.id = :groundId")
    int updateRatingAndReviewsCount(
            @Param("groundId") Long groundId,
            @Param("rating") BigDecimal rating,
            @Param("reviewsCount") Integer reviewsCount,
            @Param("now") Instant now
    );
}
