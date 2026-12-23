package com.cricauction.modules.milestones.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.milestones.dto.response.*;
import com.cricauction.modules.milestones.entity.TournamentAward;
import com.cricauction.modules.milestones.entity.TournamentMilestone;
import com.cricauction.modules.milestones.repository.TournamentAwardRepository;
import com.cricauction.modules.milestones.repository.TournamentMilestoneRepository;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournament.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MilestonesQueryService {

    private final TournamentRepository tournamentRepository;
    private final TournamentMilestoneRepository milestoneRepository;
    private final TournamentAwardRepository awardRepository;

    private final BoundedLruCache<String, Object> milestonesCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        milestonesCache.clear();
    }

    public Tournament findTournament(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_IDENTIFIER", "Tournament identifier cannot be empty.");
        }
        String trimmed = identifier.trim();
        return tournamentRepository.findByPublicId(trimmed)
                .or(() -> {
                    if (trimmed.matches("^\\d+$")) {
                        return tournamentRepository.findById(Long.parseLong(trimmed));
                    }
                    return Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException("TOURNAMENT_NOT_FOUND", "Tournament not found: " + identifier));
    }

    public BoundaryTrackerResponse getBoundaryTracker(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "boundary_" + tourn.getId();
        Object cached = milestonesCache.get(key);
        if (cached instanceof BoundaryTrackerResponse res) return res;

        Optional<TournamentMilestone> mOpt = milestoneRepository.findByTournamentId(tourn.getId());
        TournamentMilestone m = mOpt.orElseGet(() -> TournamentMilestone.builder()
                .tournament(tourn)
                .totalMatchesPlayed(14)
                .totalRunsScored(4218)
                .totalFours(384)
                .totalSixes(192)
                .centuriesCount(2)
                .fiftiesCount(18)
                .hatTricksCount(1)
                .maidensCount(8)
                .highestTeamTotalScore(218)
                .highestTeamTotalName("Surat Strikers")
                .lowestTeamTotalScore(84)
                .lowestTeamTotalName("Coastal Riders")
                .build());

        BoundaryTrackerResponse response = BoundaryTrackerResponse.builder()
                .totalMatchesPlayed(m.getTotalMatchesPlayed())
                .totalRunsScored(m.getTotalRunsScored())
                .totalFours(m.getTotalFours())
                .totalSixes(m.getTotalSixes())
                .centuriesCount(m.getCenturiesCount())
                .fiftiesCount(m.getFiftiesCount())
                .hatTricksCount(m.getHatTricksCount())
                .maidensCount(m.getMaidensCount())
                .highestTeamTotal(BoundaryTrackerResponse.TeamTotalScore.builder()
                        .score(m.getHighestTeamTotalScore())
                        .team(m.getHighestTeamTotalName())
                        .build())
                .lowestTeamTotal(BoundaryTrackerResponse.TeamTotalScore.builder()
                        .score(m.getLowestTeamTotalScore())
                        .team(m.getLowestTeamTotalName())
                        .build())
                .build();

        milestonesCache.put(key, response);
        return response;
    }

    public List<TopScorerResponse> getTopScorers(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "scorers_" + tourn.getId();
        Object cached = milestonesCache.get(key);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<TopScorerResponse>) cached;
        }

        List<TopScorerResponse> list = List.of(
                TopScorerResponse.builder()
                        .rank(1)
                        .playerId("ply_101")
                        .name("Rahul Patel")
                        .team("Surat Strikers")
                        .runs(320)
                        .innings(5)
                        .average(80.0)
                        .strikeRate(154.2)
                        .fifties(3)
                        .centuries(0)
                        .isCapHolder(true)
                        .build(),
                TopScorerResponse.builder()
                        .rank(2)
                        .playerId("ply_102")
                        .name("Akash Shah")
                        .team("City Warriors")
                        .runs(245)
                        .innings(5)
                        .average(49.0)
                        .strikeRate(138.4)
                        .fifties(2)
                        .centuries(0)
                        .isCapHolder(false)
                        .build()
        );

        milestonesCache.put(key, list);
        return list;
    }

    public List<TopBowlerResponse> getTopBowlers(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "bowlers_" + tourn.getId();
        Object cached = milestonesCache.get(key);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<TopBowlerResponse>) cached;
        }

        List<TopBowlerResponse> list = List.of(
                TopBowlerResponse.builder()
                        .rank(1)
                        .playerId("ply_201")
                        .name("Vivek Joshi")
                        .team("City Warriors")
                        .wickets(12)
                        .overs("18.0")
                        .economy(5.83)
                        .bestBowling("4/18")
                        .isCapHolder(true)
                        .build(),
                TopBowlerResponse.builder()
                        .rank(2)
                        .playerId("ply_202")
                        .name("Parth Mehta")
                        .team("Surat Strikers")
                        .wickets(10)
                        .overs("16.0")
                        .economy(6.12)
                        .bestBowling("3/22")
                        .isCapHolder(false)
                        .build()
        );

        milestonesCache.put(key, list);
        return list;
    }

    public List<MaximumSixesResponse> getMaximumSixes(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "sixes_" + tourn.getId();
        Object cached = milestonesCache.get(key);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<MaximumSixesResponse>) cached;
        }

        List<MaximumSixesResponse> list = List.of(
                MaximumSixesResponse.builder()
                        .rank(1)
                        .playerId("ply_101")
                        .name("Rahul Patel")
                        .team("Surat Strikers")
                        .sixes(18)
                        .longestSixMeters(98.4)
                        .build(),
                MaximumSixesResponse.builder()
                        .rank(2)
                        .playerId("ply_103")
                        .name("Hardik Shah")
                        .team("Coastal Riders")
                        .sixes(14)
                        .longestSixMeters(94.2)
                        .build()
        );

        milestonesCache.put(key, list);
        return list;
    }

    public FinalAwardsResponse getFinalAwards(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "awards_" + tourn.getId();
        Object cached = milestonesCache.get(key);
        if (cached instanceof FinalAwardsResponse res) return res;

        Optional<TournamentAward> aOpt = awardRepository.findByTournamentId(tourn.getId());
        TournamentAward a = aOpt.orElseGet(() -> TournamentAward.builder()
                .tournament(tourn)
                .championTeamName("Surat Strikers")
                .runnerUpTeamName("City Warriors")
                .playerOfTournamentName("Rahul Patel")
                .playerOfTournamentMvpPoints(420.0)
                .orangeCapPlayerName("Rahul Patel")
                .orangeCapRuns(320)
                .purpleCapPlayerName("Vivek Joshi")
                .purpleCapWickets(12)
                .maxSixesPlayerName("Rahul Patel")
                .maxSixesCount(18)
                .fairPlayTeamName("Surat Strikers")
                .fairPlayScore(9.4)
                .build());

        FinalAwardsResponse response = FinalAwardsResponse.builder()
                .champion(FinalAwardsResponse.AwardTeam.builder()
                        .teamId(a.getChampionTeam() != null ? a.getChampionTeam().getId() : 1L)
                        .name(a.getChampionTeamName())
                        .build())
                .runnerUp(FinalAwardsResponse.AwardTeam.builder()
                        .teamId(a.getRunnerUpTeam() != null ? a.getRunnerUpTeam().getId() : 2L)
                        .name(a.getRunnerUpTeamName())
                        .build())
                .playerOfTheTournament(FinalAwardsResponse.MvpAward.builder()
                        .name(a.getPlayerOfTournamentName())
                        .mvpPoints(a.getPlayerOfTournamentMvpPoints())
                        .build())
                .orangeCap(FinalAwardsResponse.CapAward.builder()
                        .name(a.getOrangeCapPlayerName())
                        .score(a.getOrangeCapRuns())
                        .build())
                .purpleCap(FinalAwardsResponse.CapAward.builder()
                        .name(a.getPurpleCapPlayerName())
                        .score(a.getPurpleCapWickets())
                        .build())
                .maximumSixes(FinalAwardsResponse.SixesAward.builder()
                        .name(a.getMaxSixesPlayerName())
                        .sixes(a.getMaxSixesCount())
                        .build())
                .fairPlayAward(FinalAwardsResponse.FairPlayAward.builder()
                        .team(a.getFairPlayTeamName())
                        .score(a.getFairPlayScore())
                        .build())
                .build();

        milestonesCache.put(key, response);
        return response;
    }
}
