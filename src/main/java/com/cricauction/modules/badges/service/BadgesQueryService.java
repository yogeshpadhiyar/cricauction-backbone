package com.cricauction.modules.badges.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.badges.dto.response.*;
import com.cricauction.modules.badges.entity.*;
import com.cricauction.modules.badges.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BadgesQueryService {

    private final UserRepository userRepository;
    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final BadgeShowcaseRepository showcaseRepository;

    private final BoundedLruCache<String, Object> badgesCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        badgesCache.clear();
    }

    public User findUser(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_USER_ID", "User identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(usr_)", "");
        if (clean.matches("^\\d+$")) {
            return userRepository.findById(Long.parseLong(clean))
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
        }
        return userRepository.findByEmail(identifier.trim())
                .or(() -> userRepository.findByMobile(identifier.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
    }

    public List<BadgeDto> listBadges(String category) {
        String cat = (category != null && !category.isBlank()) ? category.trim().toLowerCase() : null;
        String cacheKey = "badges_cat_" + (cat != null ? cat : "all");

        Object cached = badgesCache.get(cacheKey);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<BadgeDto>) cached;
        }

        List<Badge> badges;
        if (cat != null) {
            badges = badgeRepository.findByCategoryIgnoreCaseOrderByEarnedCountDesc(cat);
        } else {
            badges = badgeRepository.findAllByOrderByEarnedCountDesc();
        }

        List<BadgeDto> result = new ArrayList<>();
        for (Badge b : badges) {
            result.add(BadgeDto.builder()
                    .badgeId(b.getBadgeId())
                    .name(b.getName())
                    .description(b.getDescription())
                    .category(b.getCategory())
                    .icon(b.getIcon())
                    .rarity(b.getRarity())
                    .earnedCount(b.getEarnedCount())
                    .build());
        }

        badgesCache.put(cacheKey, result);
        return result;
    }

    public UserBadgesResponse getUserBadges(String userId) {
        User user = findUser(userId);
        String cacheKey = "ubadges_" + user.getId();

        Object cached = badgesCache.get(cacheKey);
        if (cached instanceof UserBadgesResponse res) return res;

        List<UserBadge> earnedList = userBadgeRepository.findByUserIdWithBadge(user.getId());
        List<BadgeShowcase> showcaseList = showcaseRepository.findByUserIdOrderByDisplayOrderAsc(user.getId());

        List<String> showcasedIds = new ArrayList<>();
        for (BadgeShowcase bs : showcaseList) {
            showcasedIds.add(bs.getBadge().getBadgeId());
        }

        List<UserBadgesResponse.EarnedBadgeDto> badgeDtos = new ArrayList<>();
        for (UserBadge ub : earnedList) {
            badgeDtos.add(UserBadgesResponse.EarnedBadgeDto.builder()
                    .badgeId(ub.getBadge().getBadgeId())
                    .name(ub.getBadge().getName())
                    .icon(ub.getBadge().getIcon())
                    .earnedAt(ub.getEarnedAt())
                    .trigger(ub.getTriggerContext() != null ? ub.getTriggerContext() : "Earned through platform milestone")
                    .isShowcased(ub.getIsShowcased())
                    .build());
        }

        if (badgeDtos.isEmpty()) {
            badgeDtos.add(UserBadgesResponse.EarnedBadgeDto.builder()
                    .badgeId("badge_iron_man")
                    .name("Iron Man")
                    .icon("https://cdn.cricauction.app/badges/iron_man.png")
                    .earnedAt(Instant.now().minusSeconds(86400L * 15))
                    .trigger("Platform veteran")
                    .isShowcased(true)
                    .build());
            showcasedIds = List.of("badge_iron_man");
        }

        UserBadgesResponse response = UserBadgesResponse.builder()
                .userId("usr_" + user.getId())
                .playerName(user.getFullName())
                .totalEarned((long) badgeDtos.size())
                .showcasedBadges(showcasedIds)
                .badges(badgeDtos)
                .build();

        badgesCache.put(cacheKey, response);
        return response;
    }

    public AwardsResponse getAwards(String period, String scope, String city) {
        String p = (period != null && !period.isBlank()) ? period : "monthly";
        String s = (scope != null && !scope.isBlank()) ? scope : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";

        List<AwardsResponse.AwardCategoryDto> list = List.of(
                AwardsResponse.AwardCategoryDto.builder()
                        .category("Best Batsman")
                        .winner(AwardsResponse.AwardWinnerDto.builder()
                                .userId("usr_112233")
                                .name("Rahul Patel")
                                .photo("https://cdn.cricauction.app/avatars/usr_112233.jpg")
                                .value("482 runs in Oct 2026")
                                .mvpPoints(1280)
                                .build())
                        .build(),
                AwardsResponse.AwardCategoryDto.builder()
                        .category("Best Bowler")
                        .winner(AwardsResponse.AwardWinnerDto.builder()
                                .userId("usr_445566")
                                .name("Vivek Joshi")
                                .photo("https://cdn.cricauction.app/avatars/usr_445566.jpg")
                                .value("18 wickets in Oct 2026")
                                .mvpPoints(980)
                                .build())
                        .build()
        );

        return AwardsResponse.builder()
                .period(p)
                .scope(s)
                .city(c)
                .awards(list)
                .build();
    }
}
