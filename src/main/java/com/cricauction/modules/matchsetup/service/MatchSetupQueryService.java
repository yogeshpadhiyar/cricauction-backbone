package com.cricauction.modules.matchsetup.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.enums.MatchStatus;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.matchsetup.dto.PowerplayOverRuleDto;
import com.cricauction.modules.matchsetup.dto.response.PreMatchSummaryResponse;
import com.cricauction.modules.matchsetup.entity.MatchGuestPlayer;
import com.cricauction.modules.matchsetup.entity.MatchLineup;
import com.cricauction.modules.matchsetup.entity.MatchRule;
import com.cricauction.modules.matchsetup.entity.MatchToss;
import com.cricauction.modules.matchsetup.repository.MatchGuestPlayerRepository;
import com.cricauction.modules.matchsetup.repository.MatchLineupRepository;
import com.cricauction.modules.matchsetup.repository.MatchRuleRepository;
import com.cricauction.modules.matchsetup.repository.MatchTossRepository;
import com.cricauction.modules.team.entity.SquadMember;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.team.repository.SquadMemberRepository;
import com.cricauction.modules.team.repository.TeamRepository;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchSetupQueryService {

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final MatchLineupRepository matchLineupRepository;
    private final MatchGuestPlayerRepository matchGuestPlayerRepository;
    private final MatchTossRepository matchTossRepository;
    private final MatchRuleRepository matchRuleRepository;
    private final SquadMemberRepository squadMemberRepository;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // High-performance Bounded LRU Cache for Pre-Match Summary (Capacity: 500, TTL: 10 seconds)
    private final BoundedLruCache<Long, PreMatchSummaryResponse> summaryCache =
            new BoundedLruCache<>(500, 10);

    public void invalidateSummaryCache(Long matchId) {
        if (matchId != null) {
            summaryCache.remove(matchId);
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

    public Team findTeam(Match match, String teamIdentifier) {
        if (teamIdentifier == null || teamIdentifier.isBlank()) {
            throw new BadRequestException("INVALID_IDENTIFIER", "Team identifier cannot be empty.");
        }
        String trimmed = teamIdentifier.trim();
        Team t1 = match.getTeam1();
        Team t2 = match.getTeam2();

        if (trimmed.equalsIgnoreCase(String.valueOf(t1.getId())) ||
                trimmed.equalsIgnoreCase(t1.getName()) ||
                (t1.getShortCode() != null && trimmed.equalsIgnoreCase(t1.getShortCode()))) {
            return t1;
        }
        if (trimmed.equalsIgnoreCase(String.valueOf(t2.getId())) ||
                trimmed.equalsIgnoreCase(t2.getName()) ||
                (t2.getShortCode() != null && trimmed.equalsIgnoreCase(t2.getShortCode()))) {
            return t2;
        }

        // Try numeric fallback
        if (trimmed.matches("^\\d+$")) {
            Long tid = Long.parseLong(trimmed);
            if (tid.equals(t1.getId())) return t1;
            if (tid.equals(t2.getId())) return t2;
        }

        throw new BadRequestException("TEAM_NOT_IN_MATCH", "Team " + teamIdentifier + " is not playing in match " + match.getPublicId());
    }

    public void validateMatchNotCompleted(Match match) {
        if (match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.ABANDONED) {
            throw new BadRequestException("MATCH_ALREADY_FINISHED", "Cannot modify setup for a completed or abandoned match.");
        }
    }

    public void validateOrganizerOrCaptain(Match match, Team team, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        // Organizer of the tournament
        if (match.getTournament().getOrganizerId() != null &&
                match.getTournament().getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        // Captain of this team
        if (team.getCaptainId() != null && team.getCaptainId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.isOrganizer()) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only the tournament organizer or team captain can perform this action.");
    }

    public void validateOrganizerOrScorer(Match match, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        // Organizer of tournament
        if (match.getTournament().getOrganizerId() != null &&
                match.getTournament().getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        // Allow organizers or captains or admin
        if (currentUser.isOrganizer() || currentUser.isCaptain() || currentUser.hasRole("scorer")) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only tournament organizers or match scorers can perform this action.");
    }

    public String resolvePlayerName(Long matchId, Long teamId, String playerId) {
        if (playerId == null || playerId.isBlank()) {
            return "Unknown";
        }
        // 1. Check guest player
        Optional<MatchGuestPlayer> guestOpt = matchGuestPlayerRepository.findByGuestId(playerId.trim());
        if (guestOpt.isPresent()) {
            return guestOpt.get().getFullName();
        }

        // 2. Check numeric ID against squad members
        String cleanId = playerId.trim().replaceFirst("^(?i)(ply_|usr_)", "");
        if (cleanId.matches("^\\d+$")) {
            Long numericId = Long.parseLong(cleanId);
            Optional<SquadMember> squadMember = squadMemberRepository.findById(numericId);
            if (squadMember.isPresent()) {
                return squadMember.get().getPlayerName();
            }
        }

        // 3. Search team squad members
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

    public String resolvePlayerRole(Long matchId, Long teamId, String playerId) {
        if (playerId == null || playerId.isBlank()) {
            return "Player";
        }
        Optional<MatchGuestPlayer> guestOpt = matchGuestPlayerRepository.findByGuestId(playerId.trim());
        if (guestOpt.isPresent()) {
            return guestOpt.get().getPlayingRole();
        }

        String cleanId = playerId.trim().replaceFirst("^(?i)(ply_|usr_)", "");
        if (teamId != null) {
            List<SquadMember> squad = squadMemberRepository.findByTeamIdOrderByIdAsc(teamId);
            for (SquadMember sm : squad) {
                if (String.valueOf(sm.getId()).equals(cleanId) ||
                        (sm.getPlayerUserId() != null && String.valueOf(sm.getPlayerUserId()).equals(cleanId))) {
                    return sm.getPlayingRole() != null ? sm.getPlayingRole() : "All-Rounder";
                }
            }
        }
        return "All-Rounder";
    }

    public PreMatchSummaryResponse getPreMatchSummary(String matchIdentifier) {
        Match match = findMatch(matchIdentifier);
        PreMatchSummaryResponse cached = summaryCache.get(match.getId());
        if (cached != null) {
            return cached;
        }

        // 1. Toss
        Optional<MatchToss> tossOpt = matchTossRepository.findByMatchIdWithTeams(match.getId());
        PreMatchSummaryResponse.TossInfo tossInfo = null;
        PreMatchSummaryResponse.ConditionInfo conditionInfo = null;

        if (tossOpt.isPresent()) {
            MatchToss t = tossOpt.get();
            tossInfo = PreMatchSummaryResponse.TossInfo.builder()
                    .winner(t.getWinnerTeam() != null ? t.getWinnerTeam().getName() : null)
                    .decision(t.getElectedTo() != null ? t.getElectedTo().name() : null)
                    .summary(t.getTossSummary())
                    .build();
            conditionInfo = PreMatchSummaryResponse.ConditionInfo.builder()
                    .pitch(t.getPitchCondition() != null ? t.getPitchCondition() : "STANDARD")
                    .weather(t.getWeatherCondition() != null ? t.getWeatherCondition() : "CLEAR")
                    .ground(t.getGroundCondition() != null ? t.getGroundCondition() : "NORMAL")
                    .ball("LEATHER")
                    .build();
        } else {
            conditionInfo = PreMatchSummaryResponse.ConditionInfo.builder()
                    .pitch("STANDARD")
                    .weather("CLEAR")
                    .ground("NORMAL")
                    .ball("LEATHER")
                    .build();
        }

        // 2. Rules
        Optional<MatchRule> ruleOpt = matchRuleRepository.findByMatchId(match.getId());
        PreMatchSummaryResponse.RuleInfo ruleInfo;
        if (ruleOpt.isPresent()) {
            MatchRule r = ruleOpt.get();
            conditionInfo.setBall(r.getBallType());
            ruleInfo = PreMatchSummaryResponse.RuleInfo.builder()
                    .totalOvers(r.getTotalOvers())
                    .maxOversPerBowler(r.getMaxOversPerBowler())
                    .freeHitEnabled(r.getFreeHitEnabled())
                    .dlsApplicable(r.getDlsApplicable())
                    .build();
        } else {
            ruleInfo = PreMatchSummaryResponse.RuleInfo.builder()
                    .totalOvers(match.getOvers())
                    .maxOversPerBowler(Math.max(1, match.getOvers() / 5))
                    .freeHitEnabled(true)
                    .dlsApplicable(false)
                    .build();
        }

        // 3. Teams and Lineups
        List<MatchLineup> lineups = matchLineupRepository.findByMatchIdWithTeam(match.getId());
        Map<Long, MatchLineup> lineupsByTeam = new HashMap<>();
        for (MatchLineup l : lineups) {
            lineupsByTeam.put(l.getTeam().getId(), l);
        }

        PreMatchSummaryResponse.TeamDetail team1Detail = buildTeamDetail(match.getId(), match.getTeam1(), lineupsByTeam.get(match.getTeam1().getId()));
        PreMatchSummaryResponse.TeamDetail team2Detail = buildTeamDetail(match.getId(), match.getTeam2(), lineupsByTeam.get(match.getTeam2().getId()));

        PreMatchSummaryResponse response = PreMatchSummaryResponse.builder()
                .matchId(match.getPublicId())
                .toss(tossInfo)
                .conditions(conditionInfo)
                .rules(ruleInfo)
                .teams(PreMatchSummaryResponse.TeamsInfo.builder()
                        .team1(team1Detail)
                        .team2(team2Detail)
                        .build())
                .build();

        summaryCache.put(match.getId(), response);
        return response;
    }

    private PreMatchSummaryResponse.TeamDetail buildTeamDetail(Long matchId, Team team, MatchLineup lineup) {
        String captainName = team.getCaptainName();
        String keeperName = null;
        List<PreMatchSummaryResponse.PlayerEntry> playingXi = new ArrayList<>();
        List<PreMatchSummaryResponse.PlayerEntry> substitutes = new ArrayList<>();

        if (lineup != null) {
            captainName = resolvePlayerName(matchId, team.getId(), lineup.getCaptainPlayerId());
            if (lineup.getWicketKeeperPlayerId() != null) {
                keeperName = resolvePlayerName(matchId, team.getId(), lineup.getWicketKeeperPlayerId());
            }

            List<String> xiIds = parseStringList(lineup.getPlayingXiJson());
            for (String pid : xiIds) {
                boolean isGuest = pid.startsWith("ply_guest_");
                playingXi.add(PreMatchSummaryResponse.PlayerEntry.builder()
                        .id(pid)
                        .name(resolvePlayerName(matchId, team.getId(), pid))
                        .role(resolvePlayerRole(matchId, team.getId(), pid))
                        .isGuest(isGuest)
                        .build());
            }

            List<String> subIds = parseStringList(lineup.getSubstitutesJson());
            for (String pid : subIds) {
                boolean isGuest = pid.startsWith("ply_guest_");
                substitutes.add(PreMatchSummaryResponse.PlayerEntry.builder()
                        .id(pid)
                        .name(resolvePlayerName(matchId, team.getId(), pid))
                        .role(resolvePlayerRole(matchId, team.getId(), pid))
                        .isGuest(isGuest)
                        .build());
            }
        } else {
            // Default: squad members of team if lineup not locked yet
            List<SquadMember> squad = squadMemberRepository.findByTeamIdOrderByIdAsc(team.getId());
            for (SquadMember sm : squad) {
                playingXi.add(PreMatchSummaryResponse.PlayerEntry.builder()
                        .id(String.valueOf(sm.getId()))
                        .name(sm.getPlayerName())
                        .role(sm.getPlayingRole() != null ? sm.getPlayingRole() : "All-Rounder")
                        .isGuest(false)
                        .build());
            }
        }

        return PreMatchSummaryResponse.TeamDetail.builder()
                .id(String.valueOf(team.getId()))
                .name(team.getName())
                .captain(captainName)
                .wicketKeeper(keeperName)
                .playingXi(playingXi)
                .substitutes(substitutes)
                .build();
    }

    public static List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public static List<PowerplayOverRuleDto> parsePowerplayList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<PowerplayOverRuleDto>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
