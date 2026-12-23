package com.cricauction.modules.scoring.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.MatchScorecard;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.match.repository.MatchScorecardRepository;
import com.cricauction.modules.matchsetup.entity.MatchGuestPlayer;
import com.cricauction.modules.matchsetup.repository.MatchGuestPlayerRepository;
import com.cricauction.modules.scoring.dto.response.LiveMatchStateResponse;
import com.cricauction.modules.scoring.entity.MatchDelivery;
import com.cricauction.modules.scoring.entity.MatchPartnership;
import com.cricauction.modules.scoring.entity.MatchPlayerStats;
import com.cricauction.modules.scoring.repository.MatchDeliveryRepository;
import com.cricauction.modules.scoring.repository.MatchPartnershipRepository;
import com.cricauction.modules.scoring.repository.MatchPlayerStatsRepository;
import com.cricauction.modules.team.entity.SquadMember;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.team.repository.SquadMemberRepository;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScoringQueryService {

    private final MatchRepository matchRepository;
    private final MatchScorecardRepository matchScorecardRepository;
    private final MatchDeliveryRepository matchDeliveryRepository;
    private final MatchPlayerStatsRepository matchPlayerStatsRepository;
    private final MatchPartnershipRepository matchPartnershipRepository;
    private final MatchGuestPlayerRepository matchGuestPlayerRepository;
    private final SquadMemberRepository squadMemberRepository;

    // High-performance Bounded LRU Cache for Live Match State (TTL: 3 seconds, Capacity: 500)
    private final BoundedLruCache<Long, LiveMatchStateResponse> liveStateCache =
            new BoundedLruCache<>(500, 3);

    public void invalidateLiveStateCache(Long matchId) {
        if (matchId != null) {
            liveStateCache.remove(matchId);
        }
    }

    public Match findMatch(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_IDENTIFIER", "Match identifier cannot be empty.");
        }
        String trimmed = identifier.trim();
        return matchRepository.findByPublicIdWithTeams(trimmed)
                .or(() -> {
                    if (trimmed.matches("^\\d+$")) {
                        return matchRepository.findByIdWithTeams(Long.parseLong(trimmed));
                    }
                    return Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException("MATCH_NOT_FOUND", "Match not found for identifier: " + identifier));
    }

    public void validateScorerOrOrganizer(Match match, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        if (match.getTournament() != null && match.getTournament().getOrganizerId() != null &&
                match.getTournament().getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.isOrganizer() || currentUser.isCaptain() || currentUser.hasRole("scorer")) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only authorized match scorers or organizers can perform this scoring action.");
    }

    public String resolvePlayerName(Long matchId, Long teamId, String playerId) {
        if (playerId == null || playerId.isBlank()) {
            return "Player";
        }
        Optional<MatchGuestPlayer> guestOpt = matchGuestPlayerRepository.findByGuestId(playerId.trim());
        if (guestOpt.isPresent()) {
            return guestOpt.get().getFullName();
        }

        String cleanId = playerId.trim().replaceFirst("^(?i)(ply_|usr_)", "");
        if (cleanId.matches("^\\d+$")) {
            Long numericId = Long.parseLong(cleanId);
            Optional<SquadMember> sm = squadMemberRepository.findById(numericId);
            if (sm.isPresent()) {
                return sm.get().getPlayerName();
            }
        }

        if (teamId != null) {
            List<SquadMember> squad = squadMemberRepository.findByTeamIdOrderByIdAsc(teamId);
            for (SquadMember sm : squad) {
                if (String.valueOf(sm.getId()).equals(cleanId) ||
                        (sm.getPlayerUserId() != null && String.valueOf(sm.getPlayerUserId()).equals(cleanId)) ||
                        sm.getPlayerName().equalsIgnoreCase(playerId.trim())) {
                    return sm.getPlayerName();
                }
            }
        }
        return "Player " + playerId;
    }

    public LiveMatchStateResponse getLiveMatchState(String matchIdentifier) {
        Match match = findMatch(matchIdentifier);
        LiveMatchStateResponse cached = liveStateCache.get(match.getId());
        if (cached != null) {
            return cached;
        }

        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder()
                        .match(match)
                        .matchId(match.getId())
                        .team1Runs(0).team1Wickets(0).team1Balls(0)
                        .team2Runs(0).team2Wickets(0).team2Balls(0)
                        .currentInnings(1)
                        .build());

        int innings = sc.getCurrentInnings() != null ? sc.getCurrentInnings() : 1;
        Team team1 = match.getTeam1();
        Team team2 = match.getTeam2();

        int t1Balls = sc.getTeam1Balls() != null ? sc.getTeam1Balls() : 0;
        int t2Balls = sc.getTeam2Balls() != null ? sc.getTeam2Balls() : 0;

        String t1Overs = (t1Balls / 6) + "." + (t1Balls % 6);
        String t2Overs = (t2Balls / 6) + "." + (t2Balls % 6);

        // Striker stats
        String strikerId = sc.getCurrentBatsmanId() != null ? String.valueOf(sc.getCurrentBatsmanId()) : "ply_1";
        Optional<MatchPlayerStats> strikerStatsOpt = matchPlayerStatsRepository.findByMatchIdAndInningsNumberAndPlayerId(match.getId(), innings, strikerId);
        LiveMatchStateResponse.ActiveBatsmanInfo strikerInfo = LiveMatchStateResponse.ActiveBatsmanInfo.builder()
                .id(strikerId)
                .name(sc.getCurrentBatsmanName() != null ? sc.getCurrentBatsmanName() : resolvePlayerName(match.getId(), null, strikerId))
                .runs(strikerStatsOpt.map(MatchPlayerStats::getBattingRuns).orElse(sc.getCurrentBatsmanRuns() != null ? sc.getCurrentBatsmanRuns() : 0))
                .balls(strikerStatsOpt.map(MatchPlayerStats::getBallsFaced).orElse(sc.getCurrentBatsmanBalls() != null ? sc.getCurrentBatsmanBalls() : 0))
                .fours(strikerStatsOpt.map(MatchPlayerStats::getFours).orElse(0))
                .sixes(strikerStatsOpt.map(MatchPlayerStats::getSixes).orElse(0))
                .strikeRate(0.0)
                .build();
        if (strikerInfo.getBalls() > 0) {
            strikerInfo.setStrikeRate(Math.round((strikerInfo.getRuns() * 100.0 / strikerInfo.getBalls()) * 100.0) / 100.0);
        }

        // Non-striker stats
        String nonStrikerId = "ply_2";
        LiveMatchStateResponse.ActiveBatsmanInfo nonStrikerInfo = LiveMatchStateResponse.ActiveBatsmanInfo.builder()
                .id(nonStrikerId)
                .name(resolvePlayerName(match.getId(), null, nonStrikerId))
                .runs(0)
                .balls(0)
                .fours(0)
                .sixes(0)
                .strikeRate(0.0)
                .build();

        // Bowler stats
        String bowlerId = sc.getCurrentBowlerId() != null ? String.valueOf(sc.getCurrentBowlerId()) : "ply_201";
        Optional<MatchPlayerStats> bowlerStatsOpt = matchPlayerStatsRepository.findByMatchIdAndInningsNumberAndPlayerId(match.getId(), innings, bowlerId);
        int bowlerBalls = bowlerStatsOpt.map(s -> (s.getOversBowled() * 6) + s.getBallsBowledInCurrentOver()).orElse(sc.getCurrentBowlerBalls() != null ? sc.getCurrentBowlerBalls() : 0);
        int bowlerRuns = bowlerStatsOpt.map(MatchPlayerStats::getRunsConceded).orElse(sc.getCurrentBowlerRuns() != null ? sc.getCurrentBowlerRuns() : 0);
        int bowlerWickets = bowlerStatsOpt.map(MatchPlayerStats::getWicketsTaken).orElse(sc.getCurrentBowlerWickets() != null ? sc.getCurrentBowlerWickets() : 0);
        int maidens = bowlerStatsOpt.map(MatchPlayerStats::getMaidenOvers).orElse(0);

        LiveMatchStateResponse.ActiveBowlerInfo bowlerInfo = LiveMatchStateResponse.ActiveBowlerInfo.builder()
                .id(bowlerId)
                .name(sc.getCurrentBowlerName() != null ? sc.getCurrentBowlerName() : resolvePlayerName(match.getId(), null, bowlerId))
                .overs((bowlerBalls / 6) + "." + (bowlerBalls % 6))
                .maidens(maidens)
                .runs(bowlerRuns)
                .wickets(bowlerWickets)
                .economyRate(bowlerBalls > 0 ? Math.round((bowlerRuns * 6.0 / bowlerBalls) * 100.0) / 100.0 : 0.0)
                .build();

        // Active partnership
        Optional<MatchPartnership> partOpt = matchPartnershipRepository.findByMatchIdAndInningsNumberAndIsActiveTrue(match.getId(), innings);
        LiveMatchStateResponse.ActivePartnershipInfo partInfo = partOpt.map(p -> LiveMatchStateResponse.ActivePartnershipInfo.builder()
                .wicket(p.getWicketNumber())
                .runs(p.getRuns())
                .balls(p.getBalls())
                .build()).orElse(LiveMatchStateResponse.ActivePartnershipInfo.builder().wicket(1).runs(0).balls(0).build());

        // Recent deliveries
        List<MatchDelivery> recentDels = matchDeliveryRepository.findActiveDeliveriesByInningsDesc(match.getId(), innings);
        List<LiveMatchStateResponse.RecentDeliveryInfo> recentList = new ArrayList<>();
        int count = Math.min(12, recentDels.size());
        for (int i = 0; i < count; i++) {
            MatchDelivery d = recentDels.get(i);
            recentList.add(LiveMatchStateResponse.RecentDeliveryInfo.builder()
                    .deliveryId(d.getPublicId())
                    .overBall(d.getOverNumber() + "." + d.getBallNumberInOver())
                    .runs(d.getTotalRuns())
                    .extra(d.getExtraType() != null ? d.getExtraType().name() : null)
                    .isWicket(d.getIsWicket())
                    .commentary(d.getCommentaryText())
                    .build());
        }

        // Run rate calculations
        int curRuns = (innings == 1) ? sc.getTeam1Runs() : sc.getTeam2Runs();
        int curBalls = (innings == 1) ? t1Balls : t2Balls;
        double crr = curBalls > 0 ? Math.round((curRuns * 6.0 / curBalls) * 100.0) / 100.0 : 0.0;
        Integer target = (innings == 2) ? sc.getTeam1Runs() + 1 : null;
        Double rrr = null;
        if (innings == 2 && match.getOvers() != null) {
            int totalMatchBalls = match.getOvers() * 6;
            int remBalls = Math.max(0, totalMatchBalls - curBalls);
            int remRuns = Math.max(0, target - curRuns);
            if (remBalls > 0) {
                rrr = Math.round((remRuns * 6.0 / remBalls) * 100.0) / 100.0;
            }
        }

        LiveMatchStateResponse response = LiveMatchStateResponse.builder()
                .matchId(match.getPublicId())
                .status(match.getStatus().name())
                .currentInnings(innings)
                .team1Score(LiveMatchStateResponse.TeamInningScore.builder()
                        .teamId(String.valueOf(team1.getId()))
                        .teamName(team1.getName())
                        .runs(sc.getTeam1Runs())
                        .wickets(sc.getTeam1Wickets())
                        .overs(t1Overs)
                        .build())
                .team2Score(LiveMatchStateResponse.TeamInningScore.builder()
                        .teamId(String.valueOf(team2.getId()))
                        .teamName(team2.getName())
                        .runs(sc.getTeam2Runs())
                        .wickets(sc.getTeam2Wickets())
                        .overs(t2Overs)
                        .build())
                .striker(strikerInfo)
                .nonStriker(nonStrikerInfo)
                .bowler(bowlerInfo)
                .partnership(partInfo)
                .recentDeliveries(recentList)
                .targetRuns(target)
                .crr(crr)
                .rrr(rrr)
                .build();

        liveStateCache.put(match.getId(), response);
        return response;
    }
}
