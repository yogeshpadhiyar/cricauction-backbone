package com.cricauction.modules.discovery.service;

import com.cricauction.modules.discovery.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface DiscoveryService {

    GlobalSearchResponse globalSearch(UserPrincipal currentUser, String query, String type, int page, int limit);

    PagedDataResponse<PlayerSearchResultResponse> searchPlayers(
            String query, String city, String state, String playingRole, String battingStyle, String bowlingStyle, int page, int limit);

    PagedDataResponse<TournamentSearchResultResponse> searchTournaments(
            String query, String city, String state, String format, String status, int page, int limit);

    PagedDataResponse<TeamSearchResultResponse> searchTeams(String query, String city, int page, int limit);

    PagedDataResponse<NearbyPlayerResponse> discoverNearbyPlayers(
            Double latitude, Double longitude, Double radiusKm, String playingRole, int page, int limit);

    List<TrendingTournamentResponse> getTrendingTournaments(String city, int limit);

    List<SuggestedPlayerResponse> getSuggestedPlayers(UserPrincipal currentUser, int limit);

    List<TrendingPlayerResponse> getTrendingPlayers(String city, int limit);

    CommunityStatsResponse getCommunityStats();
}
