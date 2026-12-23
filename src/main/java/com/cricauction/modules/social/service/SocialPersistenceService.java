package com.cricauction.modules.social.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.social.dto.response.*;
import com.cricauction.modules.social.entity.*;
import com.cricauction.modules.social.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocialPersistenceService {

    private final UserFollowRepository followRepository;
    private final ActivityFeedRepository feedRepository;
    private final FeedCheerRepository cheerRepository;
    private final FeedCommentRepository commentRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireSocialAdvisoryLock(Long userId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 12000000000L + userId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FollowActionResponse followUser(User follower, User target) {
        if (follower.getId().equals(target.getId())) {
            throw new BadRequestException("SELF_FOLLOW_FORBIDDEN", "You cannot follow yourself.");
        }
        acquireSocialAdvisoryLock(follower.getId());

        jdbcTemplate.update(
                "INSERT INTO user_follows (follower_id, following_id, created_at) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (follower_id, following_id) DO NOTHING",
                follower.getId(), target.getId()
        );

        return FollowActionResponse.builder()
                .followedUserId("usr_" + target.getId())
                .followedUserName(target.getFullName())
                .isFollowing(true)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FollowActionResponse unfollowUser(User follower, User target) {
        acquireSocialAdvisoryLock(follower.getId());

        jdbcTemplate.update(
                "DELETE FROM user_follows WHERE follower_id = ? AND following_id = ?",
                follower.getId(), target.getId()
        );

        return FollowActionResponse.builder()
                .followedUserId("usr_" + target.getId())
                .followedUserName(target.getFullName())
                .isFollowing(false)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheerActionResponse cheerFeed(ActivityFeed feed, User user) {
        int inserted = jdbcTemplate.update(
                "INSERT INTO feed_cheers (feed_id, user_id, created_at) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (feed_id, user_id) DO NOTHING",
                feed.getId(), user.getId()
        );

        if (inserted > 0) {
            jdbcTemplate.update("UPDATE activity_feed SET cheers_count = cheers_count + 1 WHERE id = ?", feed.getId());
        }

        Integer currentCheers = jdbcTemplate.queryForObject("SELECT cheers_count FROM activity_feed WHERE id = ?", Integer.class, feed.getId());

        return CheerActionResponse.builder()
                .feedId(feed.getPublicId())
                .hasUserCheered(true)
                .cheersCount(currentCheers != null ? currentCheers : 1)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheerActionResponse uncheerFeed(ActivityFeed feed, User user) {
        int deleted = jdbcTemplate.update(
                "DELETE FROM feed_cheers WHERE feed_id = ? AND user_id = ?",
                feed.getId(), user.getId()
        );

        if (deleted > 0) {
            jdbcTemplate.update("UPDATE activity_feed SET cheers_count = GREATEST(0, cheers_count - 1) WHERE id = ?", feed.getId());
        }

        Integer currentCheers = jdbcTemplate.queryForObject("SELECT cheers_count FROM activity_feed WHERE id = ?", Integer.class, feed.getId());

        return CheerActionResponse.builder()
                .feedId(feed.getPublicId())
                .hasUserCheered(false)
                .cheersCount(currentCheers != null ? currentCheers : 0)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FeedCommentResponse addComment(ActivityFeed feed, User user, String text) {
        String commentId = "cmt_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        FeedComment comment = FeedComment.builder()
                .publicId(commentId)
                .feed(feed)
                .user(user)
                .commentText(text.trim())
                .build();
        commentRepository.save(comment);

        jdbcTemplate.update("UPDATE activity_feed SET comments_count = comments_count + 1 WHERE id = ?", feed.getId());

        String photo = user.getProfilePhotoUrl() != null ? user.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + user.getId() + ".jpg";

        return FeedCommentResponse.builder()
                .commentId(commentId)
                .text(text.trim())
                .author(FeedCommentResponse.AuthorDto.builder()
                        .userId("usr_" + user.getId())
                        .name(user.getFullName())
                        .photo(photo)
                        .build())
                .createdAt(comment.getCreatedAt() != null ? comment.getCreatedAt() : java.time.Instant.now())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityFeed publishFeedEvent(User user, String type, String contentJson) {
        String publicId = "feed_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        ActivityFeed feed = ActivityFeed.builder()
                .publicId(publicId)
                .user(user)
                .activityType(type)
                .contentJson(contentJson)
                .cheersCount(0)
                .commentsCount(0)
                .isPublic(true)
                .build();
        return feedRepository.save(feed);
    }
}
