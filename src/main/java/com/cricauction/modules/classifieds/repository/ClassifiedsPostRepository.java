package com.cricauction.modules.classifieds.repository;

import com.cricauction.modules.classifieds.entity.ClassifiedsPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClassifiedsPostRepository extends JpaRepository<ClassifiedsPost, Long> {

    Optional<ClassifiedsPost> findByPublicId(String publicId);

    @Query("SELECT p FROM ClassifiedsPost p WHERE p.publicId = :identifier OR CAST(p.id AS string) = :identifier")
    Optional<ClassifiedsPost> findByIdentifier(@Param("identifier") String identifier);

    @Query("SELECT p FROM ClassifiedsPost p JOIN FETCH p.user WHERE p.status = 'ACTIVE' ORDER BY p.isFeatured DESC, p.createdAt DESC")
    Page<ClassifiedsPost> findActivePosts(Pageable pageable);

    @Query("SELECT p FROM ClassifiedsPost p JOIN FETCH p.user WHERE p.status = 'ACTIVE' AND LOWER(p.postType) = LOWER(:type) ORDER BY p.isFeatured DESC, p.createdAt DESC")
    Page<ClassifiedsPost> findActivePostsByType(@Param("type") String type, Pageable pageable);

    @Query("SELECT p FROM ClassifiedsPost p JOIN FETCH p.user WHERE p.user.id = :userId AND (:status IS NULL OR LOWER(p.status) = LOWER(:status)) ORDER BY p.createdAt DESC")
    Page<ClassifiedsPost> findMyPosts(@Param("userId") Long userId, @Param("status") String status, Pageable pageable);

    long countByStatus(String status);
    long countByPostTypeAndStatus(String postType, String status);
}
