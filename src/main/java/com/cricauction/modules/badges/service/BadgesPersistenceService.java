package com.cricauction.modules.badges.service;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.badges.dto.response.*;
import com.cricauction.modules.badges.entity.Badge;
import com.cricauction.modules.badges.entity.BadgeShowcase;
import com.cricauction.modules.badges.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class BadgesPersistenceService {

    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final BadgeShowcaseRepository showcaseRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireBadgesAdvisoryLock(Long userId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 14000000000L + userId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ShowcaseUpdateResponse setShowcase(User user, List<String> badgeIds) {
        acquireBadgesAdvisoryLock(user.getId());

        jdbcTemplate.update("UPDATE user_badges SET is_showcased = false WHERE user_id = ?", user.getId());
        jdbcTemplate.update("DELETE FROM badge_showcase WHERE user_id = ?", user.getId());

        List<String> validShowcased = new ArrayList<>();
        int order = 1;
        for (String bId : badgeIds) {
            if (order > 3) break;
            Optional<Badge> bOpt = badgeRepository.findByBadgeId(bId.trim());
            if (bOpt.isPresent()) {
                String idClean = bOpt.get().getBadgeId();
                jdbcTemplate.update(
                        "INSERT INTO badge_showcase (user_id, badge_id, display_order, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP) ON CONFLICT (user_id, badge_id) DO NOTHING",
                        user.getId(), idClean, order
                );
                jdbcTemplate.update("UPDATE user_badges SET is_showcased = true WHERE user_id = ? AND badge_id = ?", user.getId(), idClean);
                validShowcased.add(idClean);
                order++;
            }
        }

        return ShowcaseUpdateResponse.builder()
                .showcasedBadges(validShowcased)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EvaluateBadgeResponse evaluateAndAward(User user, String event, Map<String, Object> context) {
        acquireBadgesAdvisoryLock(user.getId());

        List<EvaluateBadgeResponse.AwardedBadgeDto> awarded = new ArrayList<>();
        String targetBadgeId = "badge_top_scorer";

        if ("AUCTION_SOLD".equalsIgnoreCase(event)) {
            targetBadgeId = "badge_auction_star";
        } else if ("MATCH_COMPLETED".equalsIgnoreCase(event)) {
            targetBadgeId = "badge_century_king";
        }

        Optional<Badge> badgeOpt = badgeRepository.findByBadgeId(targetBadgeId);
        if (badgeOpt.isPresent()) {
            Badge badge = badgeOpt.get();
            int inserted = jdbcTemplate.update(
                    "INSERT INTO user_badges (user_id, badge_id, trigger_context, is_showcased, earned_at) VALUES (?, ?, ?, false, CURRENT_TIMESTAMP) ON CONFLICT (user_id, badge_id) DO NOTHING",
                    user.getId(), badge.getBadgeId(), "Awarded during " + event
            );

            if (inserted > 0) {
                jdbcTemplate.update("UPDATE badges SET earned_count = earned_count + 1 WHERE badge_id = ?", badge.getBadgeId());
                awarded.add(EvaluateBadgeResponse.AwardedBadgeDto.builder()
                        .badgeId(badge.getBadgeId())
                        .name(badge.getName())
                        .build());
            }
        }

        long totalNow = userBadgeRepository.countByUserId(user.getId());

        return EvaluateBadgeResponse.builder()
                .newBadgesAwarded(awarded)
                .totalBadgesNow(totalNow)
                .build();
    }
}
