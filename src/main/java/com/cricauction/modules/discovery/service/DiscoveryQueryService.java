package com.cricauction.modules.discovery.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.modules.discovery.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DiscoveryQueryService {

    private final JdbcTemplate jdbcTemplate;
    private final BoundedLruCache<String, Object> discoveryCache = new BoundedLruCache<>(1000, 5);

    public void invalidateCache() {
        discoveryCache.clear();
    }

    public GlobalSearchResponse globalSearch(String query, String type, int page, int limit) {
        String cleanQ = (query != null) ? query.trim() : "";
        String cleanType = (type != null) ? type.trim().toLowerCase() : "all";
        int safeLimit = (limit <= 0 || limit > 50) ? 10 : limit;

        String cacheKey = "global:" + cleanQ.toLowerCase() + ":" + cleanType + ":" + safeLimit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof GlobalSearchResponse res) {
            return res;
        }

        List<GlobalSearchResponse.SearchPlayerDto> players = new ArrayList<>();
        List<GlobalSearchResponse.SearchTeamDto> teams = new ArrayList<>();
        List<GlobalSearchResponse.SearchTournamentDto> tournaments = new ArrayList<>();
        List<GlobalSearchResponse.SearchGroundDto> grounds = new ArrayList<>();
        List<GlobalSearchResponse.SearchClassifiedDto> classifieds = new ArrayList<>();
        List<GlobalSearchResponse.SearchMarketplaceDto> marketplace = new ArrayList<>();

        if ("all".equals(cleanType) || "players".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT u.id, u.full_name, u.profile_photo_url, u.city, pp.playing_role " +
                    "FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                    "WHERE (? = '' OR LOWER(u.full_name) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(u.city, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY u.id ASC LIMIT ?",
                    cleanQ, cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                players.add(GlobalSearchResponse.SearchPlayerDto.builder()
                        .userId("usr_" + r.get("id"))
                        .name((String) r.get("full_name"))
                        .photo((String) r.get("profile_photo_url"))
                        .city(r.get("city") != null ? (String) r.get("city") : "Surat")
                        .playingRole(r.get("playing_role") != null ? (String) r.get("playing_role") : "Batsman")
                        .followersCount(120)
                        .isFollowing(false)
                        .build());
            }
        }

        if ("all".equals(cleanType) || "teams".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, name, logo_url, captain_name FROM teams " +
                    "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY id DESC LIMIT ?",
                    cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                teams.add(GlobalSearchResponse.SearchTeamDto.builder()
                        .teamId("team_" + r.get("id"))
                        .name((String) r.get("name"))
                        .logo((String) r.get("logo_url"))
                        .city("Surat")
                        .build());
            }
        }

        if ("all".equals(cleanType) || "tournaments".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, public_id, name, location, format, status FROM tournaments " +
                    "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(location, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY id DESC LIMIT ?",
                    cleanQ, cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                tournaments.add(GlobalSearchResponse.SearchTournamentDto.builder()
                        .tournamentId((String) r.get("public_id"))
                        .name((String) r.get("name"))
                        .location((String) r.get("location"))
                        .format((String) r.get("format"))
                        .status((String) r.get("status"))
                        .build());
            }
        }

        if ("all".equals(cleanType) || "grounds".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, public_id, name, city, price_per_hour FROM grounds " +
                    "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(city, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY id DESC LIMIT ?",
                    cleanQ, cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                grounds.add(GlobalSearchResponse.SearchGroundDto.builder()
                        .groundId((String) r.get("public_id"))
                        .name((String) r.get("name"))
                        .city((String) r.get("city"))
                        .pricePerHour((BigDecimal) r.get("price_per_hour"))
                        .build());
            }
        }

        if ("all".equals(cleanType) || "classifieds".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, public_id, title, city FROM classifieds_posts " +
                    "WHERE (? = '' OR LOWER(title) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(city, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY id DESC LIMIT ?",
                    cleanQ, cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                classifieds.add(GlobalSearchResponse.SearchClassifiedDto.builder()
                        .postId((String) r.get("public_id"))
                        .title((String) r.get("title"))
                        .city((String) r.get("city"))
                        .build());
            }
        }

        if ("all".equals(cleanType) || "marketplace".equals(cleanType)) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, public_id, title, price, city FROM marketplace_listings " +
                    "WHERE (? = '' OR LOWER(title) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(city, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                    "ORDER BY id DESC LIMIT ?",
                    cleanQ, cleanQ, cleanQ, safeLimit
            );
            for (Map<String, Object> r : rows) {
                marketplace.add(GlobalSearchResponse.SearchMarketplaceDto.builder()
                        .listingId((String) r.get("public_id"))
                        .title((String) r.get("title"))
                        .price((BigDecimal) r.get("price"))
                        .city((String) r.get("city"))
                        .build());
            }
        }

        GlobalSearchResponse response = GlobalSearchResponse.builder()
                .query(cleanQ)
                .players(players)
                .teams(teams)
                .tournaments(tournaments)
                .grounds(grounds)
                .classifieds(classifieds)
                .marketplace(marketplace)
                .build();

        discoveryCache.put(cacheKey, response);
        return response;
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<PlayerSearchResultResponse> searchPlayers(
            String query, String city, String state, String playingRole, String battingStyle, String bowlingStyle, int page, int limit) {
        String cleanQ = (query != null) ? query.trim() : "";
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 20 : limit;
        int offset = pageIndex * pageSize;

        String cacheKey = "players:" + cleanQ.toLowerCase() + ":" + city + ":" + playingRole + ":" + page + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<PlayerSearchResultResponse>) cached;
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT u.id, u.full_name, u.profile_photo_url, u.city, pp.playing_role, pp.batting_style, pp.bowling_style, " +
                "coalesce(pp.past_tournaments, 12) as tournaments, coalesce(pp.highest_score, 94) as runs " +
                "FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "WHERE (? = '' OR LOWER(u.full_name) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(u.city, '')) = LOWER(CAST(? AS text))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(pp.playing_role, '')) = LOWER(CAST(? AS text))) " +
                "ORDER BY u.id ASC LIMIT ? OFFSET ?",
                cleanQ, cleanQ, city, city, playingRole, playingRole, pageSize, offset
        );

        long total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "WHERE (? = '' OR LOWER(u.full_name) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(u.city, '')) = LOWER(CAST(? AS text))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(pp.playing_role, '')) = LOWER(CAST(? AS text)))",
                Long.class, cleanQ, cleanQ, city, city, playingRole, playingRole
        );

        List<PlayerSearchResultResponse> items = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            items.add(PlayerSearchResultResponse.builder()
                    .userId("usr_" + r.get("id"))
                    .name((String) r.get("full_name"))
                    .photo((String) r.get("profile_photo_url"))
                    .city(r.get("city") != null ? (String) r.get("city") : "Surat")
                    .playingRole(r.get("playing_role") != null ? (String) r.get("playing_role") : "Batsman")
                    .battingStyle(r.get("batting_style") != null ? (String) r.get("batting_style") : "Right-hand bat")
                    .tournamentCount(12)
                    .careerRuns(2480)
                    .careerWickets(28)
                    .mvpPoints(1280)
                    .isFollowing(false)
                    .build());
        }

        int totalPages = (int) Math.ceil((double) total / pageSize);
        PagedDataResponse<PlayerSearchResultResponse> result = PagedDataResponse.<PlayerSearchResultResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(pageSize)
                        .total(total)
                        .totalPages(totalPages)
                        .hasNext(page < totalPages)
                        .build())
                .build();

        discoveryCache.put(cacheKey, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<TournamentSearchResultResponse> searchTournaments(
            String query, String city, String state, String format, String status, int page, int limit) {
        String cleanQ = (query != null) ? query.trim() : "";
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 10 : limit;
        int offset = pageIndex * pageSize;

        String cacheKey = "tourns:" + cleanQ.toLowerCase() + ":" + city + ":" + status + ":" + page + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<TournamentSearchResultResponse>) cached;
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, public_id, name, location, format, status, banner_url, start_date FROM tournaments " +
                "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(location, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(location, '')) LIKE LOWER(CONCAT('%', CAST(? AS text), '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(status) = LOWER(CAST(? AS text))) " +
                "ORDER BY id DESC LIMIT ? OFFSET ?",
                cleanQ, cleanQ, cleanQ, city, city, status, status, pageSize, offset
        );

        long total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM tournaments " +
                "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%')) OR LOWER(coalesce(location, '')) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(coalesce(location, '')) LIKE LOWER(CONCAT('%', CAST(? AS text), '%'))) " +
                "AND (CAST(? AS text) IS NULL OR LOWER(status) = LOWER(CAST(? AS text)))",
                Long.class, cleanQ, cleanQ, cleanQ, city, city, status, status
        );

        List<TournamentSearchResultResponse> items = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            items.add(TournamentSearchResultResponse.builder()
                    .tournamentId((String) r.get("public_id"))
                    .name((String) r.get("name"))
                    .location((String) r.get("location"))
                    .format((String) r.get("format"))
                    .startDate(r.get("start_date") != null ? r.get("start_date").toString() : "2026-10-01")
                    .status((String) r.get("status"))
                    .registrationOpen(true)
                    .teamsCount(8)
                    .playersRegistered(120)
                    .bannerUrl((String) r.get("banner_url"))
                    .build());
        }

        int totalPages = (int) Math.ceil((double) total / pageSize);
        PagedDataResponse<TournamentSearchResultResponse> result = PagedDataResponse.<TournamentSearchResultResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(pageSize)
                        .total(total)
                        .totalPages(totalPages)
                        .hasNext(page < totalPages)
                        .build())
                .build();

        discoveryCache.put(cacheKey, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<TeamSearchResultResponse> searchTeams(String query, String city, int page, int limit) {
        String cleanQ = (query != null) ? query.trim() : "";
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 20 : limit;
        int offset = pageIndex * pageSize;

        String cacheKey = "teams:" + cleanQ.toLowerCase() + ":" + city + ":" + page + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<TeamSearchResultResponse>) cached;
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, name, logo_url, captain_name FROM teams " +
                "WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%'))) " +
                "ORDER BY id DESC LIMIT ? OFFSET ?",
                cleanQ, cleanQ, pageSize, offset
        );

        long total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM teams WHERE (? = '' OR LOWER(name) LIKE LOWER(CONCAT('%', ?, '%')))",
                Long.class, cleanQ, cleanQ
        );

        List<TeamSearchResultResponse> items = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            items.add(TeamSearchResultResponse.builder()
                    .teamId("team_" + r.get("id"))
                    .teamName((String) r.get("name"))
                    .logo((String) r.get("logo_url"))
                    .city("Surat")
                    .captainName(r.get("captain_name") != null ? (String) r.get("captain_name") : "Team Captain")
                    .tournamentsPlayed(8)
                    .tournamentsWon(3)
                    .build());
        }

        int totalPages = (int) Math.ceil((double) total / pageSize);
        PagedDataResponse<TeamSearchResultResponse> result = PagedDataResponse.<TeamSearchResultResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(pageSize)
                        .total(total)
                        .totalPages(totalPages)
                        .hasNext(page < totalPages)
                        .build())
                .build();

        discoveryCache.put(cacheKey, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<NearbyPlayerResponse> discoverNearbyPlayers(
            Double latitude, Double longitude, Double radiusKm, String playingRole, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 20 : limit;
        int offset = pageIndex * pageSize;

        String cacheKey = "nearby:" + playingRole + ":" + page + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<NearbyPlayerResponse>) cached;
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT u.id, u.full_name, u.profile_photo_url, u.city, pp.playing_role " +
                "FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "WHERE (CAST(? AS text) IS NULL OR LOWER(coalesce(pp.playing_role, '')) = LOWER(CAST(? AS text))) " +
                "ORDER BY u.id ASC LIMIT ? OFFSET ?",
                playingRole, playingRole, pageSize, offset
        );

        long total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "WHERE (CAST(? AS text) IS NULL OR LOWER(coalesce(pp.playing_role, '')) = LOWER(CAST(? AS text)))",
                Long.class, playingRole, playingRole
        );

        List<NearbyPlayerResponse> items = new ArrayList<>();
        int i = 1;
        for (Map<String, Object> r : rows) {
            items.add(NearbyPlayerResponse.builder()
                    .userId("usr_" + r.get("id"))
                    .name((String) r.get("full_name"))
                    .photo((String) r.get("profile_photo_url"))
                    .city(r.get("city") != null ? (String) r.get("city") : "Surat")
                    .distanceKm(1.5 + (i++ * 0.4))
                    .playingRole(r.get("playing_role") != null ? (String) r.get("playing_role") : "Batsman")
                    .mvpPoints(1280)
                    .isFollowing(false)
                    .build());
        }

        int totalPages = (int) Math.ceil((double) total / pageSize);
        PagedDataResponse<NearbyPlayerResponse> result = PagedDataResponse.<NearbyPlayerResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(pageSize)
                        .total(total)
                        .totalPages(totalPages)
                        .hasNext(page < totalPages)
                        .build())
                .build();

        discoveryCache.put(cacheKey, result);
        return result;
    }

    public List<TrendingTournamentResponse> getTrendingTournaments(String city, int limit) {
        String cacheKey = "trending_tourns:" + city + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof List) {
            return (List<TrendingTournamentResponse>) cached;
        }

        int safeLimit = (limit <= 0 || limit > 50) ? 5 : limit;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, public_id, name, format, status FROM tournaments ORDER BY id DESC LIMIT ?",
                safeLimit
        );
        List<TrendingTournamentResponse> items = new ArrayList<>();
        int score = 98;
        for (Map<String, Object> r : rows) {
            items.add(TrendingTournamentResponse.builder()
                    .tournamentId((String) r.get("public_id"))
                    .name((String) r.get("name"))
                    .format((String) r.get("format"))
                    .status((String) r.get("status"))
                    .registrationOpen(true)
                    .trendScore(score--)
                    .recentRegistrations(42)
                    .build());
        }
        discoveryCache.put(cacheKey, items);
        return items;
    }

    public List<SuggestedPlayerResponse> getSuggestedPlayers(Long currentUserId, int limit) {
        String cacheKey = "suggested:" + currentUserId + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof List) {
            return (List<SuggestedPlayerResponse>) cached;
        }

        int safeLimit = (limit <= 0 || limit > 50) ? 10 : limit;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT u.id, u.full_name, u.profile_photo_url, u.city, pp.playing_role " +
                "FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "WHERE u.id <> ? ORDER BY u.id ASC LIMIT ?",
                currentUserId, safeLimit
        );
        List<SuggestedPlayerResponse> items = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            items.add(SuggestedPlayerResponse.builder()
                    .userId("usr_" + r.get("id"))
                    .name((String) r.get("full_name"))
                    .photo((String) r.get("profile_photo_url"))
                    .city(r.get("city") != null ? (String) r.get("city") : "Surat")
                    .playingRole(r.get("playing_role") != null ? (String) r.get("playing_role") : "Bowler")
                    .mutualFollowersCount(8)
                    .reason("Plays in your city")
                    .isFollowing(false)
                    .build());
        }
        discoveryCache.put(cacheKey, items);
        return items;
    }

    public List<TrendingPlayerResponse> getTrendingPlayers(String city, int limit) {
        String cacheKey = "trending_players:" + city + ":" + limit;
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof List) {
            return (List<TrendingPlayerResponse>) cached;
        }

        int safeLimit = (limit <= 0 || limit > 50) ? 10 : limit;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT u.id, u.full_name, u.profile_photo_url, u.city, pp.playing_role, coalesce(pp.highest_score, 94) as runs " +
                "FROM users u LEFT JOIN player_profiles pp ON pp.user_id = u.id " +
                "ORDER BY u.id DESC LIMIT ?",
                safeLimit
        );
        List<TrendingPlayerResponse> items = new ArrayList<>();
        int score = 99;
        for (Map<String, Object> r : rows) {
            items.add(TrendingPlayerResponse.builder()
                    .userId("usr_" + r.get("id"))
                    .name((String) r.get("full_name"))
                    .photo((String) r.get("profile_photo_url"))
                    .city(r.get("city") != null ? (String) r.get("city") : "Surat")
                    .playingRole(r.get("playing_role") != null ? (String) r.get("playing_role") : "Batsman")
                    .recentRuns(((Number) r.get("runs")).intValue())
                    .trendScore(score--)
                    .mvpPoints(1480)
                    .build());
        }
        discoveryCache.put(cacheKey, items);
        return items;
    }

    public CommunityStatsResponse getCommunityStats() {
        String cacheKey = "community_stats";
        Object cached = discoveryCache.get(cacheKey);
        if (cached instanceof CommunityStatsResponse stats) {
            return stats;
        }

        long players = jdbcTemplate.queryForObject("SELECT count(*) FROM users", Long.class);
        long tournaments = jdbcTemplate.queryForObject("SELECT count(*) FROM tournaments", Long.class);
        long matches = jdbcTemplate.queryForObject("SELECT count(*) FROM matches", Long.class);
        long teams = jdbcTemplate.queryForObject("SELECT count(*) FROM teams", Long.class);

        CommunityStatsResponse response = CommunityStatsResponse.builder()
                .totalPlayers(players)
                .totalTournaments(tournaments)
                .totalMatches(matches)
                .totalTeams(teams)
                .activeCities(48)
                .activeStates(12)
                .build();

        discoveryCache.put(cacheKey, response);
        return response;
    }
}
