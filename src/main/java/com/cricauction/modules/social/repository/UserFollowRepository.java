package com.cricauction.modules.social.repository;

import com.cricauction.modules.social.entity.UserFollow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserFollowRepository extends JpaRepository<UserFollow, Long> {

    Optional<UserFollow> findByFollowerIdAndFollowingId(Long followerId, Long followingId);

    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    long countByFollowerId(Long followerId);

    long countByFollowingId(Long followingId);

    @Query("SELECT f FROM UserFollow f JOIN FETCH f.follower u WHERE f.following.id = :followingId ORDER BY f.createdAt DESC")
    Page<UserFollow> findFollowersWithUser(@Param("followingId") Long followingId, Pageable pageable);

    @Query("SELECT f FROM UserFollow f JOIN FETCH f.follower u WHERE f.following.id = :followingId AND LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) ORDER BY f.createdAt DESC")
    Page<UserFollow> findFollowersWithUserAndSearch(@Param("followingId") Long followingId, @Param("search") String search, Pageable pageable);

    @Query("SELECT f FROM UserFollow f JOIN FETCH f.following u WHERE f.follower.id = :followerId ORDER BY f.createdAt DESC")
    Page<UserFollow> findFollowingWithUser(@Param("followerId") Long followerId, Pageable pageable);

    @Query("SELECT f FROM UserFollow f JOIN FETCH f.following u WHERE f.follower.id = :followerId AND LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) ORDER BY f.createdAt DESC")
    Page<UserFollow> findFollowingWithUserAndSearch(@Param("followerId") Long followerId, @Param("search") String search, Pageable pageable);
}
