package com.cricauction.modules.leaderboard.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.modules.leaderboard.dto.response.*;
import com.cricauction.modules.leaderboard.entity.LeaderboardSnapshot;
import com.cricauction.modules.leaderboard.repository.LeaderboardSnapshotRepository;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardQueryService {

    private final LeaderboardSnapshotRepository snapshotRepository;
    private final BoundedLruCache<String, Object> leaderboardCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        leaderboardCache.clear();
    }

    public BattingLeaderboardResponse getBattingLeaderboard(UserPrincipal currentUser, String scope, String city, String state, String format, String period, int page, int limit) {
        String s = (scope != null && !scope.isBlank()) ? scope.toLowerCase() : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";
        String f = (format != null && !format.isBlank()) ? format.toUpperCase() : "T20";
        String p = (period != null && !period.isBlank()) ? period : "thisMonth";
        int pg = Math.max(1, page);
        int lm = Math.min(100, Math.max(1, limit));

        String key = "lb_bat_" + s + "_" + c + "_" + f + "_" + p;
        Object cached = leaderboardCache.get(key);
        if (cached instanceof BattingLeaderboardResponse res) return res;

        List<BattingLeaderboardResponse.BattingRankItemDto> items = List.of(
                BattingLeaderboardResponse.BattingRankItemDto.builder()
                        .rank(1)
                        .userId("usr_334455")
                        .name("Prateek Shah")
                        .photo("https://cdn.cricauction.app/avatars/usr_334455.jpg")
                        .city(c)
                        .runs(520)
                        .average(new BigDecimal("74.28"))
                        .strikeRate(new BigDecimal("155.00"))
                        .matches(8)
                        .mvpPoints(1480)
                        .isMe(false)
                        .build(),
                BattingLeaderboardResponse.BattingRankItemDto.builder()
                        .rank(3)
                        .userId("usr_" + (currentUser != null ? currentUser.getId() : "112233"))
                        .name(currentUser != null ? currentUser.getFullName() : "Rahul Patel")
                        .photo("https://cdn.cricauction.app/avatars/usr_112233.jpg")
                        .city(c)
                        .runs(482)
                        .average(new BigDecimal("67.02"))
                        .strikeRate(new BigDecimal("142.50"))
                        .matches(8)
                        .mvpPoints(1280)
                        .isMe(true)
                        .build()
        );

        BattingLeaderboardResponse response = BattingLeaderboardResponse.builder()
                .scope(s)
                .city(c)
                .format(f)
                .period(p)
                .myRank(3)
                .items(items)
                .pagination(BattingLeaderboardResponse.PaginationDto.builder()
                        .page(pg)
                        .limit(lm)
                        .total(840)
                        .hasNext(true)
                        .build())
                .build();

        leaderboardCache.put(key, response);
        return response;
    }

    public BowlingLeaderboardResponse getBowlingLeaderboard(UserPrincipal currentUser, String scope, String city, String format, String period, int page, int limit) {
        String s = (scope != null && !scope.isBlank()) ? scope.toLowerCase() : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";
        int pg = Math.max(1, page);
        int lm = Math.min(100, Math.max(1, limit));

        String key = "lb_bowl_" + s + "_" + c;
        Object cached = leaderboardCache.get(key);
        if (cached instanceof BowlingLeaderboardResponse res) return res;

        List<BowlingLeaderboardResponse.BowlingRankItemDto> items = List.of(
                BowlingLeaderboardResponse.BowlingRankItemDto.builder()
                        .rank(1)
                        .userId("usr_445566")
                        .name("Vivek Joshi")
                        .photo("https://cdn.cricauction.app/avatars/usr_445566.jpg")
                        .wickets(18)
                        .economy(new BigDecimal("5.80"))
                        .average(new BigDecimal("14.20"))
                        .matches(8)
                        .mvpPoints(980)
                        .isMe(false)
                        .build()
        );

        BowlingLeaderboardResponse response = BowlingLeaderboardResponse.builder()
                .scope(s)
                .city(c)
                .myRank(12)
                .items(items)
                .pagination(BowlingLeaderboardResponse.PaginationDto.builder()
                        .page(pg)
                        .limit(lm)
                        .total(620)
                        .hasNext(true)
                        .build())
                .build();

        leaderboardCache.put(key, response);
        return response;
    }

    public MvpLeaderboardResponse getMvpLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        String s = (scope != null && !scope.isBlank()) ? scope.toLowerCase() : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";
        int pg = Math.max(1, page);
        int lm = Math.min(100, Math.max(1, limit));

        String key = "lb_mvp_" + s + "_" + c;
        Object cached = leaderboardCache.get(key);
        if (cached instanceof MvpLeaderboardResponse res) return res;

        List<MvpLeaderboardResponse.MvpRankItemDto> items = List.of(
                MvpLeaderboardResponse.MvpRankItemDto.builder()
                        .rank(1)
                        .userId("usr_334455")
                        .name("Prateek Shah")
                        .photo("https://cdn.cricauction.app/avatars/usr_334455.jpg")
                        .mvpPoints(1480)
                        .battingRuns(520)
                        .wickets(8)
                        .matches(8)
                        .isMe(false)
                        .build()
        );

        MvpLeaderboardResponse response = MvpLeaderboardResponse.builder()
                .scope(s)
                .city(c)
                .myRank(3)
                .items(items)
                .pagination(MvpLeaderboardResponse.PaginationDto.builder()
                        .page(pg)
                        .limit(lm)
                        .total(840)
                        .hasNext(true)
                        .build())
                .build();

        leaderboardCache.put(key, response);
        return response;
    }

    public TeamLeaderboardResponse getTeamLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        String s = (scope != null && !scope.isBlank()) ? scope.toLowerCase() : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";
        int pg = Math.max(1, page);
        int lm = Math.min(100, Math.max(1, limit));

        String key = "lb_team_" + s + "_" + c;
        Object cached = leaderboardCache.get(key);
        if (cached instanceof TeamLeaderboardResponse res) return res;

        List<TeamLeaderboardResponse.TeamRankItemDto> items = List.of(
                TeamLeaderboardResponse.TeamRankItemDto.builder()
                        .rank(1)
                        .teamId("team_surat_strikers")
                        .teamName("Surat Strikers")
                        .logo("https://cdn.cricauction.app/teams/surat_strikers.png")
                        .tournamentsWon(3)
                        .matchesWon(18)
                        .matchesPlayed(22)
                        .winPercentage(new BigDecimal("81.80"))
                        .totalMvpPoints(4820)
                        .build()
        );

        TeamLeaderboardResponse response = TeamLeaderboardResponse.builder()
                .scope(s)
                .city(c)
                .items(items)
                .pagination(TeamLeaderboardResponse.PaginationDto.builder()
                        .page(pg)
                        .limit(lm)
                        .total(120)
                        .hasNext(true)
                        .build())
                .build();

        leaderboardCache.put(key, response);
        return response;
    }

    public AuctionLeaderboardResponse getAuctionLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        String s = (scope != null && !scope.isBlank()) ? scope.toLowerCase() : "city";
        String c = (city != null && !city.isBlank()) ? city : "Surat";
        String p = (period != null && !period.isBlank()) ? period : "thisYear";
        int pg = Math.max(1, page);
        int lm = Math.min(100, Math.max(1, limit));

        String key = "lb_auc_" + s + "_" + c + "_" + p;
        Object cached = leaderboardCache.get(key);
        if (cached instanceof AuctionLeaderboardResponse res) return res;

        List<AuctionLeaderboardResponse.AuctionRankItemDto> items = List.of(
                AuctionLeaderboardResponse.AuctionRankItemDto.builder()
                        .rank(1)
                        .userId("usr_778899")
                        .name("Hardik Shah")
                        .photo("https://cdn.cricauction.app/avatars/usr_778899.jpg")
                        .highestSoldPrice(185000L)
                        .basePrice(5000L)
                        .multiplier(new BigDecimal("37.00"))
                        .boughtByTeam("Surat Strikers")
                        .tournamentName("Diamond City Cup 2026")
                        .build()
        );

        AuctionLeaderboardResponse response = AuctionLeaderboardResponse.builder()
                .scope(s)
                .city(c)
                .period(p)
                .items(items)
                .pagination(AuctionLeaderboardResponse.PaginationDto.builder()
                        .page(pg)
                        .limit(lm)
                        .total(280)
                        .hasNext(true)
                        .build())
                .build();

        leaderboardCache.put(key, response);
        return response;
    }
}
