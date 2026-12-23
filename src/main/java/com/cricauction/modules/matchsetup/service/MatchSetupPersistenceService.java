package com.cricauction.modules.matchsetup.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.MatchScorecard;
import com.cricauction.modules.match.entity.enums.MatchStatus;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.match.repository.MatchScorecardRepository;
import com.cricauction.modules.matchsetup.dto.request.*;
import com.cricauction.modules.matchsetup.dto.response.*;
import com.cricauction.modules.matchsetup.entity.*;
import com.cricauction.modules.matchsetup.entity.enums.SubstitutionReason;
import com.cricauction.modules.matchsetup.entity.enums.TossCall;
import com.cricauction.modules.matchsetup.entity.enums.TossDecision;
import com.cricauction.modules.matchsetup.repository.*;
import com.cricauction.modules.team.entity.Team;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MatchSetupPersistenceService {

    private final MatchRepository matchRepository;
    private final MatchScorecardRepository matchScorecardRepository;
    private final MatchLineupRepository matchLineupRepository;
    private final MatchGuestPlayerRepository matchGuestPlayerRepository;
    private final MatchTossRepository matchTossRepository;
    private final MatchRuleRepository matchRuleRepository;
    private final MatchSubstitutionRepository matchSubstitutionRepository;
    private final JdbcTemplate jdbcTemplate;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Serializes concurrent match setup operations per match using PostgreSQL Transaction Advisory Locks.
     */
    public void acquireMatchSetupAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 1000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SubmitLineupResponse submitLineup(Match match, Team team, SubmitLineupRequest request) {
        acquireMatchSetupAdvisoryLock(match.getId());

        List<String> playingXi = request.getPlayingXiPlayerIds() != null ? request.getPlayingXiPlayerIds() : Collections.emptyList();
        List<String> substitutes = request.getSubstitutePlayerIds() != null ? request.getSubstitutePlayerIds() : Collections.emptyList();
        List<String> impactNominees = request.getImpactPlayerNominees() != null ? request.getImpactPlayerNominees() : Collections.emptyList();

        String xiJson = toJson(playingXi);
        String subJson = toJson(substitutes);
        String impactJson = toJson(impactNominees);

        Optional<MatchLineup> existingOpt = matchLineupRepository.findByMatchIdAndTeamId(match.getId(), team.getId());
        MatchLineup lineup;

        if (existingOpt.isPresent()) {
            lineup = existingOpt.get();
            lineup.setCaptainPlayerId(request.getCaptainPlayerId());
            lineup.setViceCaptainPlayerId(request.getViceCaptainPlayerId());
            lineup.setWicketKeeperPlayerId(request.getWicketKeeperPlayerId());
            lineup.setPlayingXiJson(xiJson);
            lineup.setSubstitutesJson(subJson);
            lineup.setImpactNomineesJson(impactJson);
            lineup.setIsLocked(true);
            lineup.setLockedAt(Instant.now());
        } else {
            lineup = MatchLineup.builder()
                    .match(match)
                    .team(team)
                    .captainPlayerId(request.getCaptainPlayerId())
                    .viceCaptainPlayerId(request.getViceCaptainPlayerId())
                    .wicketKeeperPlayerId(request.getWicketKeeperPlayerId())
                    .playingXiJson(xiJson)
                    .substitutesJson(subJson)
                    .impactNomineesJson(impactJson)
                    .isLocked(true)
                    .lockedAt(Instant.now())
                    .build();
        }

        matchLineupRepository.save(lineup);

        return SubmitLineupResponse.builder()
                .matchId(match.getPublicId())
                .teamId(String.valueOf(team.getId()))
                .playingXiCount(playingXi.size())
                .substitutesCount(substitutes.size())
                .isLocked(true)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public GuestPlayerResponse addGuestPlayer(Match match, Team team, AddGuestPlayerRequest request) {
        String guestId = "ply_guest_" + UUID.randomUUID().toString().substring(0, 8);

        MatchGuestPlayer guestPlayer = MatchGuestPlayer.builder()
                .match(match)
                .team(team)
                .guestId(guestId)
                .fullName(request.getFullName().trim())
                .mobile(request.getMobile())
                .playingRole(request.getPlayingRole() != null ? request.getPlayingRole() : "All-Rounder")
                .battingStyle(request.getBattingStyle())
                .bowlingStyle(request.getBowlingStyle())
                .build();

        matchGuestPlayerRepository.save(guestPlayer);

        return GuestPlayerResponse.builder()
                .guestPlayerId(guestId)
                .fullName(guestPlayer.getFullName())
                .isGuest(true)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TossFlipResponse triggerToss(Match match, Team callingTeam, TriggerTossRequest request) {
        acquireMatchSetupAdvisoryLock(match.getId());

        TossCall call = TossCall.fromString(request.getCall());
        if (call == null) {
            throw new BadRequestException("INVALID_TOSS_CALL", "Toss call must be either HEADS or TAILS");
        }

        // Provably fair virtual coin toss via SecureRandom
        boolean isHeads = SECURE_RANDOM.nextBoolean();
        TossCall outcome = isHeads ? TossCall.HEADS : TossCall.TAILS;

        Team winnerTeam = (call == outcome)
                ? callingTeam
                : (callingTeam.getId().equals(match.getTeam1().getId()) ? match.getTeam2() : match.getTeam1());

        Instant now = Instant.now();
        Optional<MatchToss> existingOpt = matchTossRepository.findByMatchId(match.getId());
        MatchToss toss;
        if (existingOpt.isPresent()) {
            toss = existingOpt.get();
            toss.setCallingTeam(callingTeam);
            toss.setTossCall(call);
            toss.setTossOutcome(outcome);
            toss.setWinnerTeam(winnerTeam);
            toss.setFlippedAt(now);
        } else {
            toss = MatchToss.builder()
                    .match(match)
                    .callingTeam(callingTeam)
                    .tossCall(call)
                    .tossOutcome(outcome)
                    .winnerTeam(winnerTeam)
                    .flippedAt(now)
                    .build();
        }

        matchTossRepository.save(toss);

        return TossFlipResponse.builder()
                .matchId(match.getPublicId())
                .calledByTeamId(String.valueOf(callingTeam.getId()))
                .call(call.name())
                .tossOutcome(outcome.name())
                .winnerTeamId(String.valueOf(winnerTeam.getId()))
                .winnerTeamName(winnerTeam.getName())
                .timestamp(now)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecordTossDecisionResponse recordTossDecision(Match match, Team tossWinnerTeam, RecordTossDecisionRequest request) {
        acquireMatchSetupAdvisoryLock(match.getId());

        TossDecision decision = TossDecision.fromString(request.getElectedTo());
        if (decision == null) {
            throw new BadRequestException("INVALID_TOSS_DECISION", "Elected decision must be either BAT or BOWL");
        }

        String pitch = request.getPitchCondition() != null ? request.getPitchCondition().trim() : "STANDARD";
        String weather = request.getWeatherCondition() != null ? request.getWeatherCondition().trim() : "SUNNY";
        String ground = request.getGroundCondition() != null ? request.getGroundCondition().trim() : "NORMAL";
        String summary = tossWinnerTeam.getName() + " won the toss and elected to " + decision.name().toLowerCase() + " first";

        Instant now = Instant.now();
        Optional<MatchToss> existingOpt = matchTossRepository.findByMatchId(match.getId());
        MatchToss toss;
        if (existingOpt.isPresent()) {
            toss = existingOpt.get();
            toss.setWinnerTeam(tossWinnerTeam);
            toss.setElectedTo(decision);
            toss.setPitchCondition(pitch);
            toss.setWeatherCondition(weather);
            toss.setGroundCondition(ground);
            toss.setTossSummary(summary);
            toss.setDecidedAt(now);
        } else {
            toss = MatchToss.builder()
                    .match(match)
                    .winnerTeam(tossWinnerTeam)
                    .electedTo(decision)
                    .pitchCondition(pitch)
                    .weatherCondition(weather)
                    .groundCondition(ground)
                    .tossSummary(summary)
                    .decidedAt(now)
                    .build();
        }

        matchTossRepository.save(toss);

        return RecordTossDecisionResponse.builder()
                .matchId(match.getPublicId())
                .tossSummary(summary)
                .pitchCondition(pitch)
                .weatherCondition(weather)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MatchRulesResponse configureMatchRules(Match match, ConfigureMatchRulesRequest request) {
        acquireMatchSetupAdvisoryLock(match.getId());

        String powerplaysJson = toJson(request.getPowerplayOvers() != null ? request.getPowerplayOvers() : Collections.emptyList());

        // Update match total overs
        if (!match.getOvers().equals(request.getTotalOvers())) {
            match.setOvers(request.getTotalOvers());
            matchRepository.save(match);
        }

        Optional<MatchRule> existingOpt = matchRuleRepository.findByMatchId(match.getId());
        MatchRule rule;
        if (existingOpt.isPresent()) {
            rule = existingOpt.get();
            rule.setTotalOvers(request.getTotalOvers());
            rule.setMaxOversPerBowler(request.getMaxOversPerBowler());
            rule.setBallType(request.getBallType() != null ? request.getBallType() : "LEATHER");
            rule.setPowerplayOversJson(powerplaysJson);
            rule.setWidePenaltyRuns(request.getWidePenaltyRuns() != null ? request.getWidePenaltyRuns() : 1);
            rule.setNoBallPenaltyRuns(request.getNoBallPenaltyRuns() != null ? request.getNoBallPenaltyRuns() : 1);
            rule.setFreeHitEnabled(request.getFreeHitEnabled() != null ? request.getFreeHitEnabled() : true);
            rule.setDlsApplicable(request.getDlsApplicable() != null ? request.getDlsApplicable() : false);
        } else {
            rule = MatchRule.builder()
                    .match(match)
                    .totalOvers(request.getTotalOvers())
                    .maxOversPerBowler(request.getMaxOversPerBowler())
                    .ballType(request.getBallType() != null ? request.getBallType() : "LEATHER")
                    .powerplayOversJson(powerplaysJson)
                    .widePenaltyRuns(request.getWidePenaltyRuns() != null ? request.getWidePenaltyRuns() : 1)
                    .noBallPenaltyRuns(request.getNoBallPenaltyRuns() != null ? request.getNoBallPenaltyRuns() : 1)
                    .freeHitEnabled(request.getFreeHitEnabled() != null ? request.getFreeHitEnabled() : true)
                    .dlsApplicable(request.getDlsApplicable() != null ? request.getDlsApplicable() : false)
                    .build();
        }

        matchRuleRepository.save(rule);

        return MatchRulesResponse.builder()
                .matchId(match.getPublicId())
                .totalOvers(rule.getTotalOvers())
                .maxBowlerOvers(rule.getMaxOversPerBowler())
                .freeHitEnabled(rule.getFreeHitEnabled())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StartInningsResponse startInnings(Match match, Team battingTeam, Team bowlingTeam, StartInningsRequest request,
                                            String strikerName, String nonStrikerName, String bowlerName) {
        acquireMatchSetupAdvisoryLock(match.getId());

        Long strikerNumId = parseNumericId(request.getStrikerPlayerId());
        Long bowlerNumId = parseNumericId(request.getOpeningBowlerPlayerId());

        Optional<MatchScorecard> scOpt = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId());
        MatchScorecard scorecard;
        if (scOpt.isPresent()) {
            scorecard = scOpt.get();
            scorecard.setCurrentInnings(request.getInningsNumber());
            scorecard.setCurrentBatsmanId(strikerNumId);
            scorecard.setCurrentBatsmanName(strikerName);
            scorecard.setCurrentBatsmanRuns(0);
            scorecard.setCurrentBatsmanBalls(0);
            scorecard.setCurrentBowlerId(bowlerNumId);
            scorecard.setCurrentBowlerName(bowlerName);
            scorecard.setCurrentBowlerRuns(0);
            scorecard.setCurrentBowlerBalls(0);
            scorecard.setCurrentBowlerWickets(0);
        } else {
            scorecard = MatchScorecard.builder()
                    .match(match)
                    .matchId(match.getId())
                    .team1Runs(0)
                    .team1Wickets(0)
                    .team1Balls(0)
                    .team2Runs(0)
                    .team2Wickets(0)
                    .team2Balls(0)
                    .currentInnings(request.getInningsNumber())
                    .currentBatsmanId(strikerNumId)
                    .currentBatsmanName(strikerName)
                    .currentBatsmanRuns(0)
                    .currentBatsmanBalls(0)
                    .currentBowlerId(bowlerNumId)
                    .currentBowlerName(bowlerName)
                    .currentBowlerRuns(0)
                    .currentBowlerBalls(0)
                    .currentBowlerWickets(0)
                    .build();
        }

        matchScorecardRepository.save(scorecard);

        if (match.getStatus() == MatchStatus.UPCOMING) {
            match.setStatus(MatchStatus.LIVE);
            matchRepository.save(match);
        }

        return StartInningsResponse.builder()
                .inningsNumber(request.getInningsNumber())
                .striker(InningsPlayerSummary.builder().id(request.getStrikerPlayerId()).name(strikerName).build())
                .nonStriker(InningsPlayerSummary.builder().id(request.getNonStrikerPlayerId()).name(nonStrikerName).build())
                .bowler(InningsPlayerSummary.builder().id(request.getOpeningBowlerPlayerId()).name(bowlerName).build())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SubstitutePlayerResponse substitutePlayer(Match match, Team team, SubstitutePlayerRequest request) {
        acquireMatchSetupAdvisoryLock(match.getId());

        SubstitutionReason reason = SubstitutionReason.fromString(request.getReason());
        if (reason == null) {
            throw new BadRequestException("INVALID_REASON", "Invalid substitution reason: " + request.getReason());
        }

        Optional<MatchLineup> lineupOpt = matchLineupRepository.findByMatchIdAndTeamId(match.getId(), team.getId());
        if (lineupOpt.isPresent()) {
            MatchLineup lineup = lineupOpt.get();
            List<String> playingXi = parseList(lineup.getPlayingXiJson());
            List<String> subs = parseList(lineup.getSubstitutesJson());

            String outgoing = request.getOutgoingPlayerId().trim();
            String incoming = request.getIncomingPlayerId().trim();

            if (playingXi.contains(outgoing)) {
                playingXi.remove(outgoing);
                playingXi.add(incoming);
                subs.remove(incoming);
                subs.add(outgoing);

                lineup.setPlayingXiJson(toJson(playingXi));
                lineup.setSubstitutesJson(toJson(subs));
                matchLineupRepository.save(lineup);
            }
        }

        MatchSubstitution substitution = MatchSubstitution.builder()
                .match(match)
                .team(team)
                .outgoingPlayerId(request.getOutgoingPlayerId().trim())
                .incomingPlayerId(request.getIncomingPlayerId().trim())
                .reason(reason)
                .overNumber(request.getOverNumber())
                .build();

        matchSubstitutionRepository.save(substitution);

        return SubstitutePlayerResponse.builder()
                .replacedPlayerId(request.getOutgoingPlayerId())
                .activePlayerId(request.getIncomingPlayerId())
                .overNumber(request.getOverNumber())
                .build();
    }

    private Long parseNumericId(String idStr) {
        if (idStr == null || idStr.isBlank()) return 0L;
        String clean = idStr.trim().replaceFirst("^(?i)(ply_|usr_)", "");
        if (clean.matches("^\\d+$")) {
            return Long.parseLong(clean);
        }
        return (long) Math.abs(idStr.hashCode());
    }

    private String toJson(Object obj) {
        try {
            return OBJECT_MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return new ArrayList<>(OBJECT_MAPPER.readValue(json, new TypeReference<List<String>>() {}));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
