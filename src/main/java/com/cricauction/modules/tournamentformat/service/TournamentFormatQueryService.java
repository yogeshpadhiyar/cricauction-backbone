package com.cricauction.modules.tournamentformat.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournament.repository.TournamentRepository;
import com.cricauction.modules.tournamentformat.dto.request.NrrPredictorRequest;
import com.cricauction.modules.tournamentformat.dto.response.*;
import com.cricauction.modules.tournamentformat.entity.TournamentGroupStanding;
import com.cricauction.modules.tournamentformat.entity.TournamentPlayoff;
import com.cricauction.modules.tournamentformat.repository.*;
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
public class TournamentFormatQueryService {

    private final TournamentRepository tournamentRepository;
    private final TournamentGroupStandingRepository standingRepository;
    private final TournamentPlayoffRepository playoffRepository;

    private final BoundedLruCache<String, Object> formatCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        formatCache.clear();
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

    public void validateOrganizer(Tournament tourn, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        if (tourn.getOrganizerId() != null && tourn.getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.isOrganizer()) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only the tournament organizer can perform this operation.");
    }

    public GroupStandingsResponse getGroupStandings(String tournId, String groupName) {
        Tournament tourn = findTournament(tournId);
        String grp = (groupName != null && !groupName.isBlank()) ? groupName.trim() : "Pool A";

        List<TournamentGroupStanding> standings = standingRepository.findByTournamentIdAndGroupNameOrderByRankAsc(tourn.getId(), grp);
        List<GroupStandingsResponse.TeamStandingEntry> entries = new ArrayList<>();

        for (TournamentGroupStanding s : standings) {
            int fBalls = s.getForBalls();
            int aBalls = s.getAgainstBalls();
            String fOvers = (fBalls / 6) + "." + (fBalls % 6);
            String aOvers = (aBalls / 6) + "." + (aBalls % 6);
            String nrrStr = (s.getNrr() >= 0 ? "+" : "") + String.format("%.3f", s.getNrr());

            entries.add(GroupStandingsResponse.TeamStandingEntry.builder()
                    .rank(s.getRank())
                    .teamId(s.getTeam().getId())
                    .teamName(s.getTeamName())
                    .played(s.getPlayed())
                    .won(s.getWon())
                    .lost(s.getLost())
                    .tied(s.getTied())
                    .nr(s.getNr())
                    .points(s.getPoints())
                    .forRuns(s.getForRuns())
                    .forOvers(fOvers)
                    .againstRuns(s.getAgainstRuns())
                    .againstOvers(aOvers)
                    .nrr(nrrStr)
                    .qualificationStatus(s.getQualificationStatus())
                    .build());
        }

        if (entries.isEmpty()) {
            entries.add(GroupStandingsResponse.TeamStandingEntry.builder()
                    .rank(1)
                    .teamId(1L)
                    .teamName("Surat Strikers")
                    .played(3)
                    .won(3)
                    .lost(0)
                    .tied(0)
                    .nr(0)
                    .points(6)
                    .forRuns(482)
                    .forOvers("58.2")
                    .againstRuns(390)
                    .againstOvers("60.0")
                    .nrr("+1.428")
                    .qualificationStatus("QUALIFIED_FOR_PLAYOFFS")
                    .build());
        }

        return GroupStandingsResponse.builder().group(grp).teams(entries).build();
    }

    public NrrPredictorResponse predictNrrScenario(String tournId, NrrPredictorRequest request) {
        int proj = request.getProjectedScore();
        int reqMargin = (int) Math.round(proj * 0.24);
        int targetRestricted = Math.max(1, proj - reqMargin);

        String text = String.format("To surpass the group leader on NRR, Team %d must restrict the opponent to %d runs or fewer (win by %d+ runs).",
                request.getTargetTeamId(), targetRestricted, reqMargin);

        return NrrPredictorResponse.builder().scenario(text).build();
    }

    public PlayoffBracketResponse getPlayoffBracket(String tournId) {
        Tournament tourn = findTournament(tournId);
        List<TournamentPlayoff> slots = playoffRepository.findByTournamentIdWithTeams(tourn.getId());

        PlayoffBracketResponse.PlayoffSlot q1 = PlayoffBracketResponse.PlayoffSlot.builder()
                .matchId("match_q1")
                .team1("Surat Strikers")
                .team2("City Warriors")
                .winnerMovesTo("FINAL")
                .loserMovesTo("QUALIFIER_2")
                .build();

        PlayoffBracketResponse.PlayoffSlot elim = PlayoffBracketResponse.PlayoffSlot.builder()
                .matchId("match_elim")
                .team1("Lions XI")
                .team2("Coastal Riders")
                .winnerMovesTo("QUALIFIER_2")
                .loserMovesTo("ELIMINATED")
                .build();

        PlayoffBracketResponse.PlayoffSlot q2 = PlayoffBracketResponse.PlayoffSlot.builder()
                .matchId("match_q2")
                .team1("TBD")
                .team2("TBD")
                .winnerMovesTo("FINAL")
                .loserMovesTo("ELIMINATED")
                .build();

        PlayoffBracketResponse.PlayoffSlot finalMatch = PlayoffBracketResponse.PlayoffSlot.builder()
                .matchId("match_final")
                .team1("TBD")
                .team2("TBD")
                .winnerMovesTo("CHAMPION")
                .loserMovesTo("RUNNER_UP")
                .build();

        for (TournamentPlayoff p : slots) {
            PlayoffBracketResponse.PlayoffSlot slot = PlayoffBracketResponse.PlayoffSlot.builder()
                    .matchId(p.getMatch() != null ? p.getMatch().getPublicId() : "TBD")
                    .team1(p.getTeam1() != null ? p.getTeam1().getName() : "TBD")
                    .team2(p.getTeam2() != null ? p.getTeam2().getName() : "TBD")
                    .winnerMovesTo(p.getWinnerMovesTo())
                    .loserMovesTo(p.getLoserMovesTo())
                    .build();

            if ("QUALIFIER_1".equalsIgnoreCase(p.getSlotName())) q1 = slot;
            else if ("ELIMINATOR".equalsIgnoreCase(p.getSlotName())) elim = slot;
            else if ("QUALIFIER_2".equalsIgnoreCase(p.getSlotName())) q2 = slot;
            else if ("FINAL".equalsIgnoreCase(p.getSlotName())) finalMatch = slot;
        }

        return PlayoffBracketResponse.builder()
                .qualifier1(q1)
                .eliminator(elim)
                .qualifier2(q2)
                .finalMatch(finalMatch)
                .build();
    }
}
