package com.cricauction.modules.rainanddls.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.enums.MatchStatus;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.rainanddls.dto.request.*;
import com.cricauction.modules.rainanddls.dto.response.*;
import com.cricauction.modules.rainanddls.entity.*;
import com.cricauction.modules.rainanddls.repository.*;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.team.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RainAndDlsPersistenceService {

    private final MatchRepository matchRepository;
    private final MatchInterruptionRepository interruptionRepository;
    private final MatchDlsStateRepository dlsStateRepository;
    private final SuperOverInningsRepository superOverRepository;
    private final SuperOverDeliveryRepository superOverDeliveryRepository;
    private final TeamRepository teamRepository;
    private final DlsCalculator dlsCalculator;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Serializes concurrent DLS and Super Over operations using PostgreSQL Transaction Advisory Locks.
     */
    public void acquireRainAndDlsAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 3000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LogInterruptionResponse logInterruption(Match match, LogInterruptionRequest request) {
        acquireRainAndDlsAdvisoryLock(match.getId());
        Match freshMatch = matchRepository.findById(match.getId()).orElse(match);

        Instant now = Instant.now();
        MatchInterruption interruption = MatchInterruption.builder()
                .match(freshMatch)
                .inningsNumber(request.getInningsNumber())
                .interruptedAtOver(request.getInterruptedAtOver())
                .reason(request.getReason() != null ? request.getReason() : "RAIN")
                .interruptedAt(now)
                .build();

        interruptionRepository.save(interruption);

        return LogInterruptionResponse.builder()
                .interruptedAt(now)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DlsCalculationResponse applyDlsRecalculation(Match match, ApplyDlsRecalculationRequest request) {
        acquireRainAndDlsAdvisoryLock(match.getId());
        Match freshMatch = matchRepository.findById(match.getId()).orElse(match);

        double team1ResourcesUsed = dlsCalculator.getResourcePercentage(request.getOriginalOvers(), 0);
        double team2ResourcesAvailable = dlsCalculator.getResourcePercentage(request.getRevisedOvers(), 0);

        int revisedTarget = dlsCalculator.calculateTarget(request.getTeam1TotalRuns(), team1ResourcesUsed, team2ResourcesAvailable);
        double oversRemaining = Math.max(0.0, request.getRevisedOvers() - request.getInterruptedAtOver());

        double resLeft = dlsCalculator.getResourcePercentage(oversRemaining, request.getWicketsLostAtStoppage());
        double resConsumed = Math.max(0.0, team2ResourcesAvailable - resLeft);
        int parScoreAtRestart = dlsCalculator.calculateParScore(request.getTeam1TotalRuns(), team1ResourcesUsed, resConsumed);

        if (!freshMatch.getOvers().equals(request.getRevisedOvers())) {
            freshMatch.setOvers(request.getRevisedOvers());
            matchRepository.save(freshMatch);
        }

        Optional<MatchDlsState> existingOpt = dlsStateRepository.findByMatchId(freshMatch.getId());
        MatchDlsState state;
        if (existingOpt.isPresent()) {
            state = existingOpt.get();
            state.setInterruptedAtOver(request.getInterruptedAtOver());
            state.setWicketsLostAtStoppage(request.getWicketsLostAtStoppage());
            state.setOriginalOvers(request.getOriginalOvers());
            state.setRevisedOvers(request.getRevisedOvers());
            state.setTeam1TotalRuns(request.getTeam1TotalRuns());
            state.setTeam1ResourcesUsedPercent(team1ResourcesUsed);
            state.setTeam2ResourcesAvailablePercent(team2ResourcesAvailable);
            state.setRevisedTargetRuns(revisedTarget);
            state.setOversRemaining(oversRemaining);
            state.setParScoreAtRestart(parScoreAtRestart);
            state.setIsActive(true);
        } else {
            state = MatchDlsState.builder()
                    .match(freshMatch)
                    .interruptedAtOver(request.getInterruptedAtOver())
                    .wicketsLostAtStoppage(request.getWicketsLostAtStoppage())
                    .originalOvers(request.getOriginalOvers())
                    .revisedOvers(request.getRevisedOvers())
                    .team1TotalRuns(request.getTeam1TotalRuns())
                    .team1ResourcesUsedPercent(team1ResourcesUsed)
                    .team2ResourcesAvailablePercent(team2ResourcesAvailable)
                    .revisedTargetRuns(revisedTarget)
                    .oversRemaining(oversRemaining)
                    .parScoreAtRestart(parScoreAtRestart)
                    .isActive(true)
                    .build();
        }

        dlsStateRepository.save(state);

        return DlsCalculationResponse.builder()
                .method("DLS_V5_STANDARD")
                .team1ResourcesUsedPercent(team1ResourcesUsed)
                .team2ResourcesAvailablePercent(team2ResourcesAvailable)
                .revisedTargetRuns(revisedTarget)
                .oversRemaining(oversRemaining)
                .parScoreAtRestart(parScoreAtRestart)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InitiateSuperOverResponse initiateSuperOver(Match match, InitiateSuperOverRequest request) {
        acquireRainAndDlsAdvisoryLock(match.getId());
        Match freshMatch = matchRepository.findById(match.getId()).orElse(match);

        Team t1 = freshMatch.getTeam1();
        Team t2 = freshMatch.getTeam2();
        Team battingFirst = request.getBattingFirstTeamId().equalsIgnoreCase(String.valueOf(t2.getId())) ? t2 : t1;
        Team bowlingFirst = battingFirst.getId().equals(t1.getId()) ? t2 : t1;

        String soPublicId = "so_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        SuperOverInnings so = SuperOverInnings.builder()
                .publicId(soPublicId)
                .match(freshMatch)
                .superOverNumber(1)
                .battingFirstTeam(battingFirst)
                .bowlingFirstTeam(bowlingFirst)
                .currentInnings(1)
                .team1Runs(0)
                .team1Wickets(0)
                .team1Balls(0)
                .team2Runs(0)
                .team2Wickets(0)
                .team2Balls(0)
                .isCompleted(false)
                .build();

        superOverRepository.save(so);

        return InitiateSuperOverResponse.builder()
                .superOverId(soPublicId)
                .maxWickets(2)
                .maxOvers(1.0)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecordSuperOverDeliveryResponse recordSuperOverDelivery(Match match, RecordSuperOverDeliveryRequest request) {
        acquireRainAndDlsAdvisoryLock(match.getId());

        SuperOverInnings so = superOverRepository.findFirstByMatchIdOrderBySuperOverNumberDesc(match.getId())
                .orElseThrow(() -> new BadRequestException("NO_SUPER_OVER_COMMENCED", "No active Super Over found for match " + match.getPublicId()));

        int innings = request.getInningsNumber();
        int runsOffBat = request.getRunsOffBat();
        int extraRuns = request.getExtraRuns() != null ? request.getExtraRuns() : 0;
        int totalRuns = runsOffBat + extraRuns;

        SuperOverDelivery delivery = SuperOverDelivery.builder()
                .superOver(so)
                .inningsNumber(innings)
                .ballNumber(request.getBallNumber())
                .bowlerId(request.getBowlerId())
                .strikerId(request.getStrikerId())
                .nonStrikerId(request.getNonStrikerId())
                .runsOffBat(runsOffBat)
                .extraType(request.getExtraType())
                .extraRuns(extraRuns)
                .totalRuns(totalRuns)
                .isWicket(request.getIsWicket() != null ? request.getIsWicket() : false)
                .build();

        superOverDeliveryRepository.save(delivery);

        String scoreStr;
        if (innings == 1) {
            so.setTeam1Runs(so.getTeam1Runs() + totalRuns);
            so.setTeam1Balls(so.getTeam1Balls() + 1);
            if (delivery.getIsWicket()) {
                so.setTeam1Wickets(so.getTeam1Wickets() + 1);
            }
            if (so.getTeam1Wickets() >= 2 || so.getTeam1Balls() >= 6) {
                so.setCurrentInnings(2);
                so.setTargetForTeam2(so.getTeam1Runs() + 1);
            }
            scoreStr = so.getTeam1Runs() + "/" + so.getTeam1Wickets();
        } else {
            so.setTeam2Runs(so.getTeam2Runs() + totalRuns);
            so.setTeam2Balls(so.getTeam2Balls() + 1);
            if (delivery.getIsWicket()) {
                so.setTeam2Wickets(so.getTeam2Wickets() + 1);
            }
            scoreStr = so.getTeam2Runs() + "/" + so.getTeam2Wickets();
        }

        superOverRepository.save(so);

        return RecordSuperOverDeliveryResponse.builder()
                .ball(request.getBallNumber())
                .superOverScore(scoreStr)
                .targetForTeam2(so.getTargetForTeam2() != null ? so.getTargetForTeam2() : (so.getTeam1Runs() + 1))
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FinalizeSuperOverResponse finalizeSuperOver(Match match) {
        acquireRainAndDlsAdvisoryLock(match.getId());

        SuperOverInnings so = superOverRepository.findFirstByMatchIdOrderBySuperOverNumberDesc(match.getId())
                .orElseThrow(() -> new BadRequestException("NO_SUPER_OVER_COMMENCED", "No active Super Over found for match " + match.getPublicId()));

        Team winner;
        String resultDesc;

        if (so.getTeam1Runs() > so.getTeam2Runs()) {
            winner = so.getBattingFirstTeam();
            resultDesc = winner.getName() + " won the Super Over by " + (so.getTeam1Runs() - so.getTeam2Runs()) + " runs";
        } else if (so.getTeam2Runs() > so.getTeam1Runs()) {
            winner = so.getBowlingFirstTeam();
            resultDesc = winner.getName() + " won the Super Over by " + (2 - so.getTeam2Wickets()) + " wickets";
        } else {
            winner = so.getBattingFirstTeam();
            resultDesc = winner.getName() + " won the Super Over on boundary count";
        }

        if (!Boolean.TRUE.equals(so.getIsCompleted())) {
            so.setIsCompleted(true);
            so.setWinnerTeam(winner);
            so.setResultDescription(resultDesc);
            superOverRepository.save(so);
        }

        Match freshMatch = matchRepository.findById(match.getId()).orElse(match);
        if (freshMatch.getStatus() != MatchStatus.COMPLETED) {
            freshMatch.setStatus(MatchStatus.COMPLETED);
            freshMatch.setWinnerTeamId(winner.getId());
            freshMatch.setResultDescription(resultDesc);
            matchRepository.save(freshMatch);
        }

        return FinalizeSuperOverResponse.builder()
                .winnerTeamId(String.valueOf(winner.getId()))
                .result(resultDesc)
                .build();
    }
}
