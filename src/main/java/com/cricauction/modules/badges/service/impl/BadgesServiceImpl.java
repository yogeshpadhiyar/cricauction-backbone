package com.cricauction.modules.badges.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.badges.dto.request.*;
import com.cricauction.modules.badges.dto.response.*;
import com.cricauction.modules.badges.service.BadgesPersistenceService;
import com.cricauction.modules.badges.service.BadgesQueryService;
import com.cricauction.modules.badges.service.BadgesService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BadgesServiceImpl implements BadgesService {

    private final BadgesQueryService queryService;
    private final BadgesPersistenceService persistenceService;

    @Override
    public List<BadgeDto> listBadges(String category) {
        return queryService.listBadges(category);
    }

    @Override
    public UserBadgesResponse getMyBadges(UserPrincipal currentUser) {
        return queryService.getUserBadges(String.valueOf(currentUser.getId()));
    }

    @Override
    public UserBadgesResponse getUserBadges(UserPrincipal currentUser, String userId) {
        return queryService.getUserBadges(userId);
    }

    @Override
    public ShowcaseUpdateResponse setShowcase(UserPrincipal currentUser, SetBadgeShowcaseRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        ShowcaseUpdateResponse response = persistenceService.setShowcase(user, request.getShowcasedBadgeIds());
        queryService.invalidateCache();
        return response;
    }

    @Override
    public EvaluateBadgeResponse evaluateAndAward(EvaluateBadgeRequest request) {
        User user = queryService.findUser(request.getUserId());
        EvaluateBadgeResponse response = persistenceService.evaluateAndAward(user, request.getEvent(), request.getContext());
        queryService.invalidateCache();
        return response;
    }

    @Override
    public AwardsResponse getAwards(UserPrincipal currentUser, String period, String scope, String city) {
        return queryService.getAwards(period, scope, city);
    }
}
