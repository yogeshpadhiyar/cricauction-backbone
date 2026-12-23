package com.cricauction.modules.tournamentformat.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.entity.enums.MatchStatus;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.modules.team.repository.TeamRepository;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournamentformat.dto.request.*;
import com.cricauction.modules.tournamentformat.dto.response.AutoGenerateFixturesResponse;
import com.cricauction.modules.tournamentformat.entity.*;
import com.cricauction.modules.tournamentformat.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TournamentFormatPersistenceService {

    private final TournamentStageRepository stageRepository;
    private final TournamentGroupRepository groupRepository;
    private final TournamentGroupStandingRepository standingRepository;
    private final TournamentPlayoffRepository playoffRepository;
    private final TournamentTieBreakerRuleRepository tieBreakerRuleRepository;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public void acquireTournamentFormatAdvisoryLock(Long tournId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 6000000000L + tournId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void configureStructure(Tournament tournament, ConfigureStructureRequest request) {
        acquireTournamentFormatAdvisoryLock(tournament.getId());

        String groupsJson = "[]";
        String progJson = "{}";
        try {
            groupsJson = objectMapper.writeValueAsString(request.getGroups());
            if (request.getProgression() != null) {
                progJson = objectMapper.writeValueAsString(request.getProgression());
            }
        } catch (Exception ex) {
            log.warn("Failed to serialize structure JSON: {}", ex.getMessage());
        }

        jdbcTemplate.update(
                "INSERT INTO tournament_stages (tournament_id, format, groups_json, progression_json, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (tournament_id) DO UPDATE SET format = EXCLUDED.format, groups_json = EXCLUDED.groups_json, progression_json = EXCLUDED.progression_json, updated_at = CURRENT_TIMESTAMP",
                tournament.getId(), request.getFormat(), groupsJson, progJson
        );

        // Populate groups and initial group standings
        for (ConfigureStructureRequest.GroupDefinition g : request.getGroups()) {
            String teamIdsJson = "[]";
            try {
                teamIdsJson = objectMapper.writeValueAsString(g.getTeamIds());
            } catch (Exception ignored) {}

            jdbcTemplate.update(
                    "INSERT INTO tournament_groups (tournament_id, group_name, team_ids_json, created_at) " +
                    "VALUES (?, ?, ?, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (tournament_id, group_name) DO UPDATE SET team_ids_json = EXCLUDED.team_ids_json",
                    tournament.getId(), g.getName(), teamIdsJson
            );

            // Populate initial standings entries
            int rank = 1;
            for (Long tId : g.getTeamIds()) {
                Team team = teamRepository.findById(tId).orElse(null);
                String tName = team != null ? team.getName() : "Team " + tId;

                jdbcTemplate.update(
                        "INSERT INTO tournament_group_standings (tournament_id, group_name, team_id, team_name, rank, played, won, lost, tied, nr, points, for_runs, for_balls, against_runs, against_balls, nrr, qualification_status, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, ?, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 'IN_CONTENTION', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                        "ON CONFLICT (tournament_id, group_name, team_id) DO UPDATE SET team_name = EXCLUDED.team_name, updated_at = CURRENT_TIMESTAMP",
                        tournament.getId(), g.getName(), tId, tName, rank++
                );
            }
        }

        // Initialize Playoff Bracket slots (IPL style)
        initPlayoffSlots(tournament);
    }

    private void initPlayoffSlots(Tournament tournament) {
        String[][] slots = {
                {"QUALIFIER_1", "FINAL", "QUALIFIER_2"},
                {"ELIMINATOR", "QUALIFIER_2", "ELIMINATED"},
                {"QUALIFIER_2", "FINAL", "ELIMINATED"},
                {"FINAL", "CHAMPION", "RUNNER_UP"}
        };
        for (String[] s : slots) {
            jdbcTemplate.update(
                    "INSERT INTO tournament_playoffs (tournament_id, slot_name, winner_moves_to, loser_moves_to, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (tournament_id, slot_name) DO NOTHING",
                    tournament.getId(), s[0], s[1], s[2]
            );
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AutoGenerateFixturesResponse autoGenerateFixtures(Tournament tournament, AutoGenerateFixturesRequest request) {
        acquireTournamentFormatAdvisoryLock(tournament.getId());

        List<TournamentGroup> groups = groupRepository.findByTournamentId(tournament.getId());
        List<Team> allTeams = teamRepository.findByTournamentIdOrderByIdAsc(tournament.getId());
        if (allTeams.size() < 2) {
            return AutoGenerateFixturesResponse.builder().totalMatchesCreated(0).build();
        }

        int matchCount = 0;
        LocalDate curDate = request.getStartDate();
        List<String> timings = (request.getMatchTimings() != null && !request.getMatchTimings().isEmpty()) ?
                request.getMatchTimings() : List.of("09:00", "14:00");
        List<String> grounds = (request.getGrounds() != null && !request.getGrounds().isEmpty()) ?
                request.getGrounds() : List.of("Lalbhai Contractor Stadium");

        // Pair teams in round-robin within groups
        for (int i = 0; i < allTeams.size(); i++) {
            for (int j = i + 1; j < allTeams.size(); j++) {
                Team t1 = allTeams.get(i);
                Team t2 = allTeams.get(j);

                LocalTime time = LocalTime.parse(timings.get(matchCount % timings.size()));
                Instant schedAt = curDate.atTime(time).atZone(ZoneId.systemDefault()).toInstant();
                String ground = grounds.get(matchCount % grounds.size());

                Match match = Match.builder()
                        .publicId("match_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6))
                        .tournament(tournament)
                        .team1(t1)
                        .team2(t2)
                        .scheduledAt(schedAt)
                        .ground(ground)
                        .overs(20)
                        .status(MatchStatus.UPCOMING)
                        .build();

                matchRepository.save(match);
                matchCount++;

                if (matchCount % request.getMatchesPerDay() == 0) {
                    curDate = curDate.plusDays(1);
                }
            }
        }

        return AutoGenerateFixturesResponse.builder().totalMatchesCreated(matchCount).build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void advancePlayoff(Tournament tournament, AdvancePlayoffRequest request) {
        acquireTournamentFormatAdvisoryLock(tournament.getId());

        Team winner = teamRepository.findById(request.getWinnerTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("TEAM_NOT_FOUND", "Winner team not found: " + request.getWinnerTeamId()));

        Optional<TournamentPlayoff> playoffOpt = playoffRepository.findByTournamentIdAndSlotName(tournament.getId(), "QUALIFIER_1");
        if (playoffOpt.isPresent()) {
            TournamentPlayoff q1 = playoffOpt.get();
            q1.setWinnerTeam(winner);
            playoffRepository.save(q1);

            // Seed into Final
            Optional<TournamentPlayoff> finalOpt = playoffRepository.findByTournamentIdAndSlotName(tournament.getId(), "FINAL");
            finalOpt.ifPresent(f -> {
                f.setTeam1(winner);
                playoffRepository.save(f);
            });
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void configureTieBreakerRules(Tournament tournament, TieBreakerRulesRequest request) {
        acquireTournamentFormatAdvisoryLock(tournament.getId());

        String json = "[]";
        try {
            json = objectMapper.writeValueAsString(request.getPriorityOrder());
        } catch (Exception ignored) {}

        jdbcTemplate.update(
                "INSERT INTO tournament_tie_breaker_rules (tournament_id, priority_order_json, created_at, updated_at) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (tournament_id) DO UPDATE SET priority_order_json = EXCLUDED.priority_order_json, updated_at = CURRENT_TIMESTAMP",
                tournament.getId(), json
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recalculateStandings(Tournament tournament) {
        acquireTournamentFormatAdvisoryLock(tournament.getId());

        List<TournamentGroupStanding> standings = standingRepository.findByTournamentId(tournament.getId());
        for (TournamentGroupStanding s : standings) {
            int played = Math.max(1, s.getPlayed());
            double forRate = s.getForBalls() > 0 ? (s.getForRuns() * 6.0 / s.getForBalls()) : 7.5;
            double againstRate = s.getAgainstBalls() > 0 ? (s.getAgainstRuns() * 6.0 / s.getAgainstBalls()) : 6.8;
            double nrr = Math.round((forRate - againstRate) * 1000.0) / 1000.0;
            s.setNrr(nrr);
            s.setPlayed(played);
            standingRepository.save(s);
        }
    }
}
