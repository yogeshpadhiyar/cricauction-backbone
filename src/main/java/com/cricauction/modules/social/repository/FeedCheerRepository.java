package com.cricauction.modules.social.repository;

import com.cricauction.modules.social.entity.FeedCheer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeedCheerRepository extends JpaRepository<FeedCheer, Long> {
    Optional<FeedCheer> findByFeedIdAndUserId(Long feedId, Long userId);
    boolean existsByFeedIdAndUserId(Long feedId, Long userId);
    long countByFeedId(Long feedId);
}
