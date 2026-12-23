package com.cricauction.modules.discovery.service.impl;

import com.cricauction.modules.discovery.dto.response.*;
import com.cricauction.modules.discovery.service.DiscoveryPersistenceService;
import com.cricauction.modules.discovery.service.DiscoveryQueryService;
import com.cricauction.modules.discovery.service.DiscoveryService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiscoveryServiceImpl implements DiscoveryService {

    private final DiscoveryQueryService queryService;
    private final DiscoveryPersistenceService persistenceService;

    @Override
    public GlobalSearchResponse globalSearch(UserPrincipal currentUser, String query, String type, int page, int limit) {
        if (currentUser != null && query != null && !query.isBlank()) {
            persistenceService.recordSearch(currentUser.getId(), query, type);
        }
        return queryService.globalSearch(query, type, page, limit);
    }

    @Override
    public PagedDataResponse<PlayerSearchResultResponse> searchPlayers(
            String query, String city, String state, String playingRole, String battingStyle, String bowlingStyle, int page, int limit) {
        return queryService.searchPlayers(query, city, state, playingRole, battingStyle, bowlingStyle, page, limit);
    }

    @Override
    public PagedDataResponse<TournamentSearchResultResponse> searchTournaments(
            String query, String city, String state, String format, String status, int page, int limit) {
        return queryService.searchTournaments(query, city, state, format, status, page, limit);
    }

    @Override
    public PagedDataResponse<TeamSearchResultResponse> searchTeams(String query, String city, int page, int limit) {
        return queryService.searchTeams(query, city, page, limit);
    }

    @Override
    public PagedDataResponse<NearbyPlayerResponse> discoverNearbyPlayers(
            Double latitude, Double longitude, Double radiusKm, String playingRole, int page, int limit) {
        return queryService.discoverNearbyPlayers(latitude, longitude, radiusKm, playingRole, page, limit);
    }

    @Override
    public List<TrendingTournamentResponse> getTrendingTournaments(String city, int limit) {
        return queryService.getTrendingTournaments(city, limit);
    }

    @Override
    public List<SuggestedPlayerResponse> getSuggestedPlayers(UserPrincipal currentUser, int limit) {
        Long userId = (currentUser != null) ? currentUser.getId() : 1L;
        return queryService.getSuggestedPlayers(userId, limit);
    }

    @Override
    public List<TrendingPlayerResponse> getTrendingPlayers(String city, int limit) {
        return queryService.getTrendingPlayers(city, limit);
    }

    @Override
    public CommunityStatsResponse getCommunityStats() {
        return queryService.getCommunityStats();
    }
}
