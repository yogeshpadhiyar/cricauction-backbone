package com.cricauction.modules.scoring.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.MatchScorecard;
import com.cricauction.modules.match.entity.enums.MatchStatus;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.match.repository.MatchScorecardRepository;
import com.cricauction.modules.scoring.dto.request.*;
import com.cricauction.modules.scoring.dto.response.*;
import com.cricauction.modules.scoring.entity.DeliveryCoordinates;
import com.cricauction.modules.scoring.entity.MatchDelivery;
import com.cricauction.modules.scoring.entity.MatchPartnership;
import com.cricauction.modules.scoring.entity.MatchPlayerStats;
import com.cricauction.modules.scoring.entity.enums.*;
import com.cricauction.modules.scoring.repository.DeliveryCoordinatesRepository;
import com.cricauction.modules.scoring.repository.MatchDeliveryRepository;
import com.cricauction.modules.scoring.repository.MatchPartnershipRepository;
import com.cricauction.modules.scoring.repository.MatchPlayerStatsRepository;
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
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoringPersistenceService {

    private final MatchRepository matchRepository;
    private final MatchScorecardRepository matchScorecardRepository;
    private final MatchDeliveryRepository matchDeliveryRepository;
    private final DeliveryCoordinatesRepository deliveryCoordinatesRepository;
    private final MatchPlayerStatsRepository matchPlayerStatsRepository;
    private final MatchPartnershipRepository matchPartnershipRepository;
    private final TeamRepository teamRepository;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Serializes concurrent deliveries and scoring events per match using PostgreSQL Transaction Advisory Locks.
     */
    public void acquireScoringAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 2000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecordDeliveryResponse recordDelivery(Match match, RecordDeliveryRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        int innings = request.getInningsNumber();
        int runsOffBat = request.getRunsOffBat() != null ? request.getRunsOffBat() : 0;
        ExtraType extraType = ExtraType.fromString(request.getExtraType());
        int extraRuns = request.getExtraRuns() != null ? request.getExtraRuns() : 0;
        if (extraType != null && extraRuns == 0) {
            extraRuns = (extraType == ExtraType.WIDE || extraType == ExtraType.NO_BALL) ? 1 : 0;
        }
        int totalRuns = runsOffBat + extraRuns;
        boolean isLegalBall = (extraType != ExtraType.WIDE && extraType != ExtraType.NO_BALL);

        // 1. Generate unique delivery public ID
        String deliveryPublicId = "del_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        // 2. Persist MatchDelivery
        MatchDelivery delivery = MatchDelivery.builder()
                .publicId(deliveryPublicId)
                .match(match)
                .inningsNumber(innings)
                .overNumber(request.getOverNumber())
                .ballNumberInOver(request.getBallNumberInOver())
                .legalBallNumber(isLegalBall ? 1 : 0)
                .bowlerId(request.getBowlerId())
                .strikerId(request.getStrikerId())
                .nonStrikerId(request.getNonStrikerId())
                .runsOffBat(runsOffBat)
                .extraType(extraType)
                .extraRuns(extraRuns)
                .totalRuns(totalRuns)
                .isBoundary(request.getIsBoundary() != null ? request.getIsBoundary() : (runsOffBat == 4 || runsOffBat == 6))
                .boundaryType(BoundaryType.fromString(request.getBoundaryType()))
                .isWicket(request.getIsWicket() != null ? request.getIsWicket() : false)
                .ballSpeedKmph(request.getBallSpeedKmph())
                .isFreeHit(false)
                .isUndone(false)
                .build();

        if (request.getDismissal() != null) {
            delivery.setDismissalType(DismissalType.fromString(request.getDismissal().getType()));
            delivery.setDismissedPlayerId(request.getDismissal().getDismissedPlayerId());
            delivery.setDismissedRole(DismissedRole.fromString(request.getDismissal().getDismissedRole()));
            delivery.setPrimaryFielderId(request.getDismissal().getPrimaryFielderId());
            delivery.setSecondaryFielderId(request.getDismissal().getSecondaryFielderId());
            delivery.setIsDirectHit(request.getDismissal().getIsDirectHit());
        }

        matchDeliveryRepository.save(delivery);

        // Spatial coordinates if provided
        if (request.getCoordinates() != null) {
            DeliveryCoordinates coords = DeliveryCoordinates.builder()
                    .delivery(delivery)
                    .wagonWheelAngleDegrees(request.getCoordinates().getWagonWheelAngleDegrees())
                    .wagonWheelZone(request.getCoordinates().getWagonWheelZone())
                    .wagonWheelDistanceMeters(request.getCoordinates().getWagonWheelDistanceMeters())
                    .pitchMapX(request.getCoordinates().getPitchMapX())
                    .pitchMapY(request.getCoordinates().getPitchMapY())
                    .pitchLength(request.getCoordinates().getPitchLength())
                    .pitchLine(request.getCoordinates().getPitchLine())
                    .build();
            deliveryCoordinatesRepository.save(coords);
        }

        // 3. Fast State Scorecard update
        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).currentInnings(innings).build());

        sc.setCurrentInnings(innings);
        sc.setCurrentBatsmanId(parseNumeric(request.getStrikerId()));
        sc.setCurrentBowlerId(parseNumeric(request.getBowlerId()));

        if (innings == 1) {
            sc.setTeam1Runs(sc.getTeam1Runs() + totalRuns);
            if (isLegalBall) sc.setTeam1Balls(sc.getTeam1Balls() + 1);
            if (delivery.getIsWicket()) sc.setTeam1Wickets(sc.getTeam1Wickets() + 1);
        } else {
            sc.setTeam2Runs(sc.getTeam2Runs() + totalRuns);
            if (isLegalBall) sc.setTeam2Balls(sc.getTeam2Balls() + 1);
            if (delivery.getIsWicket()) sc.setTeam2Wickets(sc.getTeam2Wickets() + 1);
        }
        matchScorecardRepository.save(sc);

        // 4. Update MatchPlayerStats
        MatchPlayerStats strikerStats = getOrCreatePlayerStats(match, innings, request.getStrikerId(), "Striker");
        strikerStats.setBattingRuns(strikerStats.getBattingRuns() + runsOffBat);
        if (extraType != ExtraType.WIDE) {
            strikerStats.setBallsFaced(strikerStats.getBallsFaced() + 1);
        }
        if (delivery.getIsBoundary()) {
            if (runsOffBat == 6 || delivery.getBoundaryType() == BoundaryType.SIX) {
                strikerStats.setSixes(strikerStats.getSixes() + 1);
            } else {
                strikerStats.setFours(strikerStats.getFours() + 1);
            }
        }
        matchPlayerStatsRepository.save(strikerStats);

        MatchPlayerStats bowlerStats = getOrCreatePlayerStats(match, innings, request.getBowlerId(), "Bowler");
        if (extraType != ExtraType.BYE && extraType != ExtraType.LEG_BYE) {
            bowlerStats.setRunsConceded(bowlerStats.getRunsConceded() + totalRuns);
        }
        if (isLegalBall) {
            bowlerStats.setBallsBowledInCurrentOver(bowlerStats.getBallsBowledInCurrentOver() + 1);
            if (bowlerStats.getBallsBowledInCurrentOver() >= 6) {
                bowlerStats.setOversBowled(bowlerStats.getOversBowled() + 1);
                bowlerStats.setBallsBowledInCurrentOver(0);
            }
        }
        if (delivery.getIsWicket() && delivery.getDismissalType() != DismissalType.RUN_OUT) {
            bowlerStats.setWicketsTaken(bowlerStats.getWicketsTaken() + 1);
        }
        matchPlayerStatsRepository.save(bowlerStats);

        // 5. Update Partnership
        MatchPartnership partnership = getOrCreateActivePartnership(match, innings, request.getStrikerId(), request.getNonStrikerId());
        partnership.setRuns(partnership.getRuns() + totalRuns);
        if (isLegalBall) {
            partnership.setBalls(partnership.getBalls() + 1);
        }
        matchPartnershipRepository.save(partnership);

        // 6. Build response
        int currentRuns = (innings == 1) ? sc.getTeam1Runs() : sc.getTeam2Runs();
        int currentWickets = (innings == 1) ? sc.getTeam1Wickets() : sc.getTeam2Wickets();
        int currentBalls = (innings == 1) ? sc.getTeam1Balls() : sc.getTeam2Balls();
        String oversStr = (currentBalls / 6) + "." + (currentBalls % 6);
        double crr = currentBalls > 0 ? Math.round((currentRuns * 6.0 / currentBalls) * 100.0) / 100.0 : 0.0;

        int bBalls = (bowlerStats.getOversBowled() * 6) + bowlerStats.getBallsBowledInCurrentOver();
        String bowlerOversStr = (bBalls / 6) + "." + (bBalls % 6);

        return RecordDeliveryResponse.builder()
                .deliveryId(deliveryPublicId)
                .inningsScore(RecordDeliveryResponse.InningsScoreSummary.builder()
                        .runs(currentRuns)
                        .wickets(currentWickets)
                        .overs(oversStr)
                        .crr(crr)
                        .build())
                .striker(RecordDeliveryResponse.StrikerSummary.builder()
                        .id(request.getStrikerId())
                        .runs(strikerStats.getBattingRuns())
                        .balls(strikerStats.getBallsFaced())
                        .fours(strikerStats.getFours())
                        .sixes(strikerStats.getSixes())
                        .build())
                .bowler(RecordDeliveryResponse.BowlerSummary.builder()
                        .id(request.getBowlerId())
                        .overs(bowlerOversStr)
                        .maidens(bowlerStats.getMaidenOvers())
                        .runs(bowlerStats.getRunsConceded())
                        .wickets(bowlerStats.getWicketsTaken())
                        .build())
                .nextFreeHit(extraType == ExtraType.NO_BALL)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecordWicketResponse recordWicket(Match match, RecordWicketRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        int innings = request.getInningsNumber();
        String deliveryPublicId = "del_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        DismissalType dismissalType = DismissalType.fromString(request.getDismissal().getType());
        String dismissedId = request.getDismissal().getDismissedPlayerId();
        DismissedRole role = DismissedRole.fromString(request.getDismissal().getDismissedRole());
        int runsBeforeOut = request.getDismissal().getRunsCompletedBeforeOut() != null ? request.getDismissal().getRunsCompletedBeforeOut() : 0;

        MatchDelivery delivery = MatchDelivery.builder()
                .publicId(deliveryPublicId)
                .match(match)
                .inningsNumber(innings)
                .overNumber(request.getOverNumber())
                .ballNumberInOver(request.getBallNumberInOver())
                .legalBallNumber(1)
                .bowlerId(request.getBowlerId())
                .strikerId(request.getStrikerId())
                .nonStrikerId(request.getNonStrikerId())
                .runsOffBat(runsBeforeOut)
                .totalRuns(runsBeforeOut)
                .isWicket(true)
                .dismissalType(dismissalType)
                .dismissedPlayerId(dismissedId)
                .dismissedRole(role)
                .primaryFielderId(request.getDismissal().getPrimaryFielderId())
                .secondaryFielderId(request.getDismissal().getSecondaryFielderId())
                .isDirectHit(request.getDismissal().getIsDirectHit())
                .isUndone(false)
                .build();

        matchDeliveryRepository.save(delivery);

        // Scorecard update
        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).currentInnings(innings).build());

        if (innings == 1) {
            sc.setTeam1Runs(sc.getTeam1Runs() + runsBeforeOut);
            sc.setTeam1Balls(sc.getTeam1Balls() + 1);
            sc.setTeam1Wickets(sc.getTeam1Wickets() + 1);
        } else {
            sc.setTeam2Runs(sc.getTeam2Runs() + runsBeforeOut);
            sc.setTeam2Balls(sc.getTeam2Balls() + 1);
            sc.setTeam2Wickets(sc.getTeam2Wickets() + 1);
        }

        if (request.getNextBatsmanId() != null) {
            sc.setCurrentBatsmanId(parseNumeric(request.getNextBatsmanId()));
        }
        matchScorecardRepository.save(sc);

        // Player stats
        MatchPlayerStats dismissedStats = getOrCreatePlayerStats(match, innings, dismissedId, "Batsman");
        dismissedStats.setBattingRuns(dismissedStats.getBattingRuns() + runsBeforeOut);
        dismissedStats.setBallsFaced(dismissedStats.getBallsFaced() + 1);
        dismissedStats.setIsOut(true);
        dismissedStats.setDismissalSummary(dismissalType.name());
        matchPlayerStatsRepository.save(dismissedStats);

        MatchPlayerStats bowlerStats = getOrCreatePlayerStats(match, innings, request.getBowlerId(), "Bowler");
        bowlerStats.setRunsConceded(bowlerStats.getRunsConceded() + runsBeforeOut);
        bowlerStats.setBallsBowledInCurrentOver(bowlerStats.getBallsBowledInCurrentOver() + 1);
        if (bowlerStats.getBallsBowledInCurrentOver() >= 6) {
            bowlerStats.setOversBowled(bowlerStats.getOversBowled() + 1);
            bowlerStats.setBallsBowledInCurrentOver(0);
        }
        if (dismissalType != DismissalType.RUN_OUT) {
            bowlerStats.setWicketsTaken(bowlerStats.getWicketsTaken() + 1);
        }
        matchPlayerStatsRepository.save(bowlerStats);

        // Partnership rotation
        Optional<MatchPartnership> currentPart = matchPartnershipRepository.findByMatchIdAndInningsNumberAndIsActiveTrue(match.getId(), innings);
        currentPart.ifPresent(p -> {
            p.setIsActive(false);
            p.setRuns(p.getRuns() + runsBeforeOut);
            p.setBalls(p.getBalls() + 1);
            matchPartnershipRepository.save(p);
        });

        int currentWickets = (innings == 1) ? sc.getTeam1Wickets() : sc.getTeam2Wickets();
        String nextPartner = (role == DismissedRole.STRIKER) ? request.getNonStrikerId() : request.getStrikerId();
        MatchPartnership newPart = MatchPartnership.builder()
                .match(match)
                .inningsNumber(innings)
                .wicketNumber(currentWickets + 1)
                .batsman1Id(nextPartner)
                .batsman2Id(request.getNextBatsmanId() != null ? request.getNextBatsmanId() : "next_batsman")
                .runs(0)
                .balls(0)
                .isActive(true)
                .build();
        matchPartnershipRepository.save(newPart);

        int currentRuns = (innings == 1) ? sc.getTeam1Runs() : sc.getTeam2Runs();
        int currentBalls = (innings == 1) ? sc.getTeam1Balls() : sc.getTeam2Balls();
        String oversStr = (currentBalls / 6) + "." + (currentBalls % 6);

        return RecordWicketResponse.builder()
                .deliveryId(deliveryPublicId)
                .fallOfWicket(RecordWicketResponse.FallOfWicketSummary.builder()
                        .wicketNumber(currentWickets)
                        .teamScore(currentRuns)
                        .overs(oversStr)
                        .dismissedPlayer(dismissedId)
                        .howOut(dismissalType.name())
                        .build())
                .newBatsmanAtCrease(request.getNextBatsmanId())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UndoDeliveryResponse undoDelivery(Match match) {
        acquireScoringAdvisoryLock(match.getId());

        Optional<MatchDelivery> lastDeliveryOpt = matchDeliveryRepository.findLastActiveDelivery(match.getId());
        if (lastDeliveryOpt.isEmpty()) {
            throw new BadRequestException("NO_DELIVERY_TO_UNDO", "No active deliveries found to undo in this match.");
        }

        MatchDelivery del = lastDeliveryOpt.get();
        del.setIsUndone(true);
        matchDeliveryRepository.save(del);

        int innings = del.getInningsNumber();
        boolean wasLegal = (del.getExtraType() != ExtraType.WIDE && del.getExtraType() != ExtraType.NO_BALL);
        int totalRuns = del.getTotalRuns();

        // Roll back scorecard
        Optional<MatchScorecard> scOpt = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId());
        if (scOpt.isPresent()) {
            MatchScorecard sc = scOpt.get();
            if (innings == 1) {
                sc.setTeam1Runs(Math.max(0, sc.getTeam1Runs() - totalRuns));
                if (wasLegal) sc.setTeam1Balls(Math.max(0, sc.getTeam1Balls() - 1));
                if (del.getIsWicket()) sc.setTeam1Wickets(Math.max(0, sc.getTeam1Wickets() - 1));
            } else {
                sc.setTeam2Runs(Math.max(0, sc.getTeam2Runs() - totalRuns));
                if (wasLegal) sc.setTeam2Balls(Math.max(0, sc.getTeam2Balls() - 1));
                if (del.getIsWicket()) sc.setTeam2Wickets(Math.max(0, sc.getTeam2Wickets() - 1));
            }
            matchScorecardRepository.save(sc);

            int runs = (innings == 1) ? sc.getTeam1Runs() : sc.getTeam2Runs();
            int wickets = (innings == 1) ? sc.getTeam1Wickets() : sc.getTeam2Wickets();
            int balls = (innings == 1) ? sc.getTeam1Balls() : sc.getTeam2Balls();
            String oversStr = (balls / 6) + "." + (balls % 6);

            return UndoDeliveryResponse.builder()
                    .restoredScore(UndoDeliveryResponse.RestoredScore.builder()
                            .runs(runs)
                            .wickets(wickets)
                            .overs(oversStr)
                            .build())
                    .activeStrikerId(del.getStrikerId())
                    .activeBowlerId(del.getBowlerId())
                    .build();
        }

        return UndoDeliveryResponse.builder().build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void editDelivery(Match match, String deliveryId, EditHistoricalDeliveryRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        MatchDelivery delivery = matchDeliveryRepository.findByPublicId(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("DELIVERY_NOT_FOUND", "Delivery not found for ID: " + deliveryId));

        int oldTotalRuns = delivery.getTotalRuns();
        int newRunsOffBat = request.getCorrectedRunsOffBat();
        int newExtraRuns = request.getCorrectedExtraRuns() != null ? request.getCorrectedExtraRuns() : 0;
        int newTotalRuns = newRunsOffBat + newExtraRuns;
        int runDelta = newTotalRuns - oldTotalRuns;

        delivery.setRunsOffBat(newRunsOffBat);
        delivery.setExtraType(ExtraType.fromString(request.getCorrectedExtraType()));
        delivery.setExtraRuns(newExtraRuns);
        delivery.setTotalRuns(newTotalRuns);
        matchDeliveryRepository.save(delivery);

        // Adjust scorecard
        matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId()).ifPresent(sc -> {
            if (delivery.getInningsNumber() == 1) {
                sc.setTeam1Runs(Math.max(0, sc.getTeam1Runs() + runDelta));
            } else {
                sc.setTeam2Runs(Math.max(0, sc.getTeam2Runs() + runDelta));
            }
            matchScorecardRepository.save(sc);
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompleteOverResponse completeOver(Match match, CompleteOverRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        int completedOver = request.getCompletedOverNumber();
        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).build());

        int innings = sc.getCurrentInnings() != null ? sc.getCurrentInnings() : 1;
        List<MatchDelivery> overDeliveries = matchDeliveryRepository.findDeliveriesInOver(match.getId(), innings, completedOver);

        int runsInOver = overDeliveries.stream().mapToInt(MatchDelivery::getTotalRuns).sum();
        boolean isMaiden = (!overDeliveries.isEmpty() && runsInOver == 0);

        // Swap ends
        String prevStriker = sc.getCurrentBatsmanId() != null ? String.valueOf(sc.getCurrentBatsmanId()) : "ply_101";
        String prevNonStriker = "ply_102";
        String newStriker = prevNonStriker;
        String newNonStriker = prevStriker;

        sc.setCurrentBowlerId(parseNumeric(request.getNextBowlerPlayerId()));
        matchScorecardRepository.save(sc);

        return CompleteOverResponse.builder()
                .completedOver(completedOver)
                .maidenOver(isMaiden)
                .runsInOver(runsInOver)
                .newStriker(newStriker)
                .newNonStriker(newNonStriker)
                .incomingBowler(CompleteOverResponse.IncomingBowlerSummary.builder()
                        .id(request.getNextBowlerPlayerId())
                        .name("Next Bowler")
                        .oversRemaining(3)
                        .build())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RetireBatsmanResponse retireBatsman(Match match, RetireBatsmanRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        RetirementType type = RetirementType.fromString(request.getRetirementType());
        boolean isHurt = (type == RetirementType.RETIRED_HURT);

        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).build());

        int innings = sc.getCurrentInnings() != null ? sc.getCurrentInnings() : 1;
        MatchPlayerStats stats = getOrCreatePlayerStats(match, innings, request.getPlayerId(), "Batsman");
        stats.setIsOut(!isHurt);
        stats.setDismissalSummary(type.name());
        matchPlayerStatsRepository.save(stats);

        if (request.getIncomingBatsmanId() != null) {
            sc.setCurrentBatsmanId(parseNumeric(request.getIncomingBatsmanId()));
            matchScorecardRepository.save(sc);
        }

        return RetireBatsmanResponse.builder()
                .retiredPlayerId(request.getPlayerId())
                .canResumeLater(isHurt)
                .activeStrikerId(request.getIncomingBatsmanId())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void addCommentary(Match match, String deliveryId, AddCommentaryNoteRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        MatchDelivery delivery = matchDeliveryRepository.findByPublicId(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("DELIVERY_NOT_FOUND", "Delivery not found for ID: " + deliveryId));

        delivery.setCommentaryText(request.getCommentaryText().trim());
        delivery.setIsMilestone(request.getIsMilestone() != null && request.getIsMilestone());
        matchDeliveryRepository.save(delivery);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ConcludeInningsResponse concludeInnings(Match match, Integer inningsNumber, ConcludeInningsRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).build());

        int totalRuns = (inningsNumber == 1) ? sc.getTeam1Runs() : sc.getTeam2Runs();
        int totalWickets = (inningsNumber == 1) ? sc.getTeam1Wickets() : sc.getTeam2Wickets();
        int totalBalls = (inningsNumber == 1) ? sc.getTeam1Balls() : sc.getTeam2Balls();
        String oversStr = (totalBalls / 6) + "." + (totalBalls % 6);

        int targetRuns = (inningsNumber == 1) ? totalRuns + 1 : totalRuns;
        int maxOvers = match.getOvers() != null ? match.getOvers() : 20;
        double rrr = (inningsNumber == 1) ? Math.round((targetRuns * 1.0 / maxOvers) * 100.0) / 100.0 : 0.0;

        if (inningsNumber == 1) {
            sc.setCurrentInnings(2);
            matchScorecardRepository.save(sc);
        }

        return ConcludeInningsResponse.builder()
                .inningsNumber(inningsNumber)
                .totalRuns(totalRuns)
                .totalWickets(totalWickets)
                .totalOvers(oversStr)
                .targetRuns(targetRuns)
                .requiredRunRate(rrr)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FinalizeMatchResponse finalizeMatch(Match match, FinalizeMatchRequest request) {
        acquireScoringAdvisoryLock(match.getId());

        Team winnerTeam = null;
        if (request.getWinnerTeamId().equalsIgnoreCase(String.valueOf(match.getTeam1().getId()))) {
            winnerTeam = match.getTeam1();
        } else if (request.getWinnerTeamId().equalsIgnoreCase(String.valueOf(match.getTeam2().getId()))) {
            winnerTeam = match.getTeam2();
        } else {
            winnerTeam = match.getTeam1();
        }

        match.setStatus(MatchStatus.COMPLETED);
        match.setWinnerTeamId(winnerTeam.getId());
        String resultDesc = winnerTeam.getName() + " won by " + request.getWinMargin();
        match.setResultDescription(resultDesc);
        matchRepository.save(match);

        return FinalizeMatchResponse.builder()
                .matchId(match.getPublicId())
                .status("COMPLETED")
                .result(resultDesc)
                .playerOfTheMatch(request.getPlayerOfTheMatchId() != null ? request.getPlayerOfTheMatchId() : "N/A")
                .build();
    }

    private MatchPlayerStats getOrCreatePlayerStats(Match match, Integer innings, String playerId, String defaultName) {
        return matchPlayerStatsRepository.findByMatchIdAndInningsNumberAndPlayerId(match.getId(), innings, playerId)
                .orElseGet(() -> MatchPlayerStats.builder()
                        .match(match)
                        .inningsNumber(innings)
                        .playerId(playerId)
                        .playerName(defaultName + " " + playerId)
                        .battingRuns(0)
                        .ballsFaced(0)
                        .fours(0)
                        .sixes(0)
                        .isOut(false)
                        .oversBowled(0)
                        .ballsBowledInCurrentOver(0)
                        .maidenOvers(0)
                        .runsConceded(0)
                        .wicketsTaken(0)
                        .dotsBowled(0)
                        .build());
    }

    private MatchPartnership getOrCreateActivePartnership(Match match, Integer innings, String b1, String b2) {
        return matchPartnershipRepository.findByMatchIdAndInningsNumberAndIsActiveTrue(match.getId(), innings)
                .orElseGet(() -> MatchPartnership.builder()
                        .match(match)
                        .inningsNumber(innings)
                        .wicketNumber(1)
                        .batsman1Id(b1)
                        .batsman2Id(b2)
                        .runs(0)
                        .balls(0)
                        .isActive(true)
                        .build());
    }

    private Long parseNumeric(String str) {
        if (str == null || str.isBlank()) return 0L;
        String clean = str.trim().replaceFirst("^(?i)(ply_|usr_)", "");
        if (clean.matches("^\\d+$")) {
            return Long.parseLong(clean);
        }
        return (long) Math.abs(str.hashCode());
    }
}
