package com.cricauction.modules.classifieds.service;

import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.classifieds.dto.request.*;
import com.cricauction.modules.classifieds.dto.response.*;
import com.cricauction.modules.classifieds.entity.*;
import com.cricauction.modules.classifieds.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassifiedsPersistenceService {

    private final ClassifiedsPostRepository postRepository;
    private final ClassifiedsResponseRepository responseRepository;
    private final ClassifiedsReportRepository reportRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireClassifiedsAdvisoryLock(Long userId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 16000000000L + userId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateClassifiedsPostResponse createPost(User user, CreateClassifiedsPostRequest request) {
        acquireClassifiedsAdvisoryLock(user.getId());

        String postId = "clf_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        LocalDate expires = request.getExpiresAt() != null ? request.getExpiresAt() : LocalDate.now().plusDays(30);

        ClassifiedsPost post = ClassifiedsPost.builder()
                .publicId(postId)
                .user(user)
                .postType(request.getType().trim().toUpperCase())
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .city(request.getCity() != null ? request.getCity().trim() : "Surat")
                .state(request.getState() != null ? request.getState().trim() : "Gujarat")
                .format(request.getFormat() != null ? request.getFormat().trim() : "T20")
                .playerRole(request.getPlayerRole() != null ? request.getPlayerRole().trim() : "Batsman")
                .availability(request.getAvailability() != null ? request.getAvailability().trim() : "Weekends")
                .contactPreference(request.getContactPreference() != null ? request.getContactPreference().trim() : "IN_APP")
                .status("ACTIVE")
                .responsesCount(0)
                .isFeatured(false)
                .expiresAt(expires)
                .build();

        postRepository.save(post);

        return CreateClassifiedsPostResponse.builder()
                .postId(postId)
                .type(post.getPostType())
                .status("ACTIVE")
                .expiresAt(expires)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RespondClassifiedsResponse respondToPost(User user, ClassifiedsPost post, String message) {
        String respId = "clf_resp_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        ClassifiedsResponse response = ClassifiedsResponse.builder()
                .publicId(respId)
                .post(post)
                .user(user)
                .message(message.trim())
                .status("UNREAD")
                .build();

        responseRepository.save(response);
        jdbcTemplate.update("UPDATE classifieds_posts SET responses_count = responses_count + 1 WHERE id = ?", post.getId());

        return RespondClassifiedsResponse.builder()
                .responseId(respId)
                .postId(post.getPublicId())
                .status("SENT")
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updatePost(User user, ClassifiedsPost post, UpdateClassifiedsPostRequest request) {
        if (!post.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("ACCESS_DENIED", "Only the author can update this post.");
        }
        if (request.getTitle() != null && !request.getTitle().isBlank()) post.setTitle(request.getTitle().trim());
        if (request.getDescription() != null && !request.getDescription().isBlank()) post.setDescription(request.getDescription().trim());
        if (request.getAvailability() != null && !request.getAvailability().isBlank()) post.setAvailability(request.getAvailability().trim());
        if (request.getExpiresAt() != null) post.setExpiresAt(request.getExpiresAt());
        postRepository.save(post);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void closePost(User user, ClassifiedsPost post) {
        if (!post.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("ACCESS_DENIED", "Only the author can close this post.");
        }
        post.setStatus("CLOSED");
        postRepository.save(post);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reportPost(User user, ClassifiedsPost post, String reason, String description) {
        ClassifiedsReport report = ClassifiedsReport.builder()
                .post(post)
                .user(user)
                .reason(reason.trim())
                .description(description != null ? description.trim() : null)
                .build();
        reportRepository.save(report);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BoostClassifiedsResponse boostPost(User user, ClassifiedsPost post, int durationDays, String targetScope) {
        if (!post.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("ACCESS_DENIED", "Only the author can boost this post.");
        }
        LocalDate until = LocalDate.now().plusDays(Math.max(1, durationDays));
        post.setIsFeatured(true);
        post.setBoostedUntil(until);
        postRepository.save(post);

        return BoostClassifiedsResponse.builder()
                .postId(post.getPublicId())
                .boostedUntil(until)
                .isFeatured(true)
                .build();
    }
}
