package com.cricauction.modules.social.repository;

import com.cricauction.modules.social.entity.FeedComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeedCommentRepository extends JpaRepository<FeedComment, Long> {
    Optional<FeedComment> findByPublicId(String publicId);

    @Query("SELECT c FROM FeedComment c JOIN FETCH c.user WHERE c.feed.id = :feedId ORDER BY c.createdAt ASC")
    Page<FeedComment> findByFeedIdWithUser(@Param("feedId") Long feedId, Pageable pageable);

    long countByFeedId(Long feedId);
}
