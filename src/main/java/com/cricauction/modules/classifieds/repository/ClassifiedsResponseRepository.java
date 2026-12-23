package com.cricauction.modules.classifieds.repository;

import com.cricauction.modules.classifieds.entity.ClassifiedsResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassifiedsResponseRepository extends JpaRepository<ClassifiedsResponse, Long> {

    @Query("SELECT r FROM ClassifiedsResponse r JOIN FETCH r.user WHERE r.post.id = :postId ORDER BY r.createdAt DESC")
    List<ClassifiedsResponse> findByPostIdWithUser(@Param("postId") Long postId);

    long countByPostId(Long postId);
}
