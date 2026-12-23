package com.cricauction.modules.social.repository;

import com.cricauction.modules.social.entity.ActivityFeed;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ActivityFeedRepository extends JpaRepository<ActivityFeed, Long> {

    Optional<ActivityFeed> findByPublicId(String publicId);

    @Query("SELECT f FROM ActivityFeed f WHERE f.publicId = :identifier OR CAST(f.id AS string) = :identifier")
    Optional<ActivityFeed> findByIdentifier(@Param("identifier") String identifier);

    @Query("SELECT f FROM ActivityFeed f JOIN FETCH f.user WHERE f.isPublic = true ORDER BY f.createdAt DESC")
    Page<ActivityFeed> findPublicFeed(Pageable pageable);

    @Query("SELECT f FROM ActivityFeed f JOIN FETCH f.user WHERE f.isPublic = true AND LOWER(f.activityType) LIKE LOWER(CONCAT('%', :type, '%')) ORDER BY f.createdAt DESC")
    Page<ActivityFeed> findPublicFeedByType(@Param("type") String type, Pageable pageable);

    @Query("SELECT f FROM ActivityFeed f JOIN FETCH f.user WHERE (f.user.id = :userId OR f.user.id IN (SELECT uf.following.id FROM UserFollow uf WHERE uf.follower.id = :userId)) ORDER BY f.createdAt DESC")
    Page<ActivityFeed> findPersonalizedFeed(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT f FROM ActivityFeed f JOIN FETCH f.user WHERE (f.user.id = :userId OR f.user.id IN (SELECT uf.following.id FROM UserFollow uf WHERE uf.follower.id = :userId)) AND LOWER(f.activityType) LIKE LOWER(CONCAT('%', :type, '%')) ORDER BY f.createdAt DESC")
    Page<ActivityFeed> findPersonalizedFeedByType(@Param("userId") Long userId, @Param("type") String type, Pageable pageable);
}
