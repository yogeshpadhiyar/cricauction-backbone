package com.cricauction.modules.officials.repository;

import com.cricauction.modules.officials.entity.OfficialRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfficialRatingRepository extends JpaRepository<OfficialRating, Long> {

    List<OfficialRating> findByOfficialUserId(Long officialUserId);

    @Query("SELECT AVG(r.rating) FROM OfficialRating r WHERE r.officialUser.id = :userId")
    Double getAverageRatingForOfficial(@Param("userId") Long userId);

    long countByOfficialUserId(Long userId);
}
