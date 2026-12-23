package com.cricauction.modules.rainanddls.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.MatchScorecard;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.match.repository.MatchScorecardRepository;
import com.cricauction.modules.rainanddls.dto.response.DlsParScoreResponse;
import com.cricauction.modules.rainanddls.entity.MatchDlsState;
import com.cricauction.modules.rainanddls.repository.MatchDlsStateRepository;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RainAndDlsQueryService {

    private final MatchRepository matchRepository;
    private final MatchScorecardRepository matchScorecardRepository;
    private final MatchDlsStateRepository matchDlsStateRepository;
    private final DlsCalculator dlsCalculator;

    private final BoundedLruCache<Long, DlsParScoreResponse> parScoreCache =
            new BoundedLruCache<>(500, 3);

    public void invalidateParScoreCache(Long matchId) {
        if (matchId != null) {
            parScoreCache.remove(matchId);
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
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only authorized scorers or organizers can perform this action.");
    }

    public DlsParScoreResponse getDlsParScore(String matchIdentifier) {
        Match match = findMatch(matchIdentifier);
        DlsParScoreResponse cached = parScoreCache.get(match.getId());
        if (cached != null) {
            return cached;
        }

        MatchScorecard sc = matchScorecardRepository.findByMatchIdWithMatchAndTeams(match.getId())
                .orElseGet(() -> MatchScorecard.builder().match(match).matchId(match.getId()).build());

        Optional<MatchDlsState> dlsOpt = matchDlsStateRepository.findByMatchId(match.getId());

        int currentScore = (sc.getCurrentInnings() == 2) ? sc.getTeam2Runs() : sc.getTeam1Runs();
        int currentWickets = (sc.getCurrentInnings() == 2) ? sc.getTeam2Wickets() : sc.getTeam1Wickets();
        int balls = (sc.getCurrentInnings() == 2) ? sc.getTeam2Balls() : sc.getTeam1Balls();
        double currentOver = (balls / 6) + ((balls % 6) / 10.0);

        int team1Runs = sc.getTeam1Runs();
        int matchOvers = match.getOvers() != null ? match.getOvers() : 20;
        double oversRemaining = Math.max(0.0, matchOvers - currentOver);

        int parScore = 0;
        if (dlsOpt.isPresent()) {
            MatchDlsState state = dlsOpt.get();
            double resTotal = state.getTeam2ResourcesAvailablePercent();
            double resLeft = dlsCalculator.getResourcePercentage(oversRemaining, currentWickets);
            double resConsumed = Math.max(0.0, resTotal - resLeft);
            parScore = dlsCalculator.calculateParScore(state.getTeam1TotalRuns(), state.getTeam1ResourcesUsedPercent(), resConsumed);
        } else {
            // Dynamic DLS calculation from innings 1 total
            double resTotal = dlsCalculator.getResourcePercentage(matchOvers, 0);
            double resLeft = dlsCalculator.getResourcePercentage(oversRemaining, currentWickets);
            double resConsumed = Math.max(0.0, resTotal - resLeft);
            parScore = dlsCalculator.calculateParScore(Math.max(1, team1Runs), resTotal, resConsumed);
        }

        int diff = currentScore - parScore;
        String status;
        if (diff > 0) {
            status = "AHEAD_BY_" + diff + "_RUNS";
        } else if (diff < 0) {
            status = "BEHIND_BY_" + Math.abs(diff) + "_RUNS";
        } else {
            status = "LEVEL_WITH_PAR";
        }

        DlsParScoreResponse response = DlsParScoreResponse.builder()
                .currentOver(currentOver)
                .currentScore(currentScore)
                .wicketsDown(currentWickets)
                .parScore(parScore)
                .status(status)
                .build();

        parScoreCache.put(match.getId(), response);
        return response;
    }
}
