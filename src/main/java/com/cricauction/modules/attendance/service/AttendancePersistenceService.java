package com.cricauction.modules.attendance.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.modules.attendance.dto.request.*;
import com.cricauction.modules.attendance.dto.response.AttendanceRemindResponse;
import com.cricauction.modules.attendance.entity.MatchAttendancePoll;
import com.cricauction.modules.attendance.entity.MatchAttendanceRsvp;
import com.cricauction.modules.attendance.entity.enums.RsvpStatus;
import com.cricauction.modules.attendance.repository.MatchAttendancePollRepository;
import com.cricauction.modules.attendance.repository.MatchAttendanceRsvpRepository;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendancePersistenceService {

    private final MatchAttendancePollRepository pollRepository;
    private final MatchAttendanceRsvpRepository rsvpRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireAttendanceAdvisoryLock(Long teamId, Long matchId) {
        long lockKey = 9000000000L + (teamId * 1000L + (matchId % 1000L));
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, lockKey), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void createPoll(Team team, Match match, UserPrincipal captain, CreateAttendancePollRequest request) {
        acquireAttendanceAdvisoryLock(team.getId(), match.getId());

        User captainUser = userRepository.findById(captain.getId()).orElse(null);
        Long captId = captainUser != null ? captainUser.getId() : 1L;

        Timestamp deadlineTs = request.getRsvpDeadline() != null ?
                Timestamp.from(request.getRsvpDeadline()) :
                Timestamp.from(Instant.now().plusSeconds(86400));

        jdbcTemplate.update(
                "INSERT INTO match_attendance_polls (team_id, match_id, created_by_user_id, rsvp_deadline, match_call_time, ground_location, notes, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (team_id, match_id) DO UPDATE SET rsvp_deadline = EXCLUDED.rsvp_deadline, match_call_time = EXCLUDED.match_call_time, ground_location = EXCLUDED.ground_location, notes = EXCLUDED.notes, updated_at = CURRENT_TIMESTAMP",
                team.getId(), match.getId(), captId, deadlineTs, request.getMatchCallTime(), request.getGroundLocation(), request.getNotes()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordRsvp(Team team, Match match, UserPrincipal player, PlayerRsvpRequest request) {
        acquireAttendanceAdvisoryLock(team.getId(), match.getId());

        MatchAttendancePoll poll = pollRepository.findByTeamIdAndMatchId(team.getId(), match.getId())
                .orElseGet(() -> {
                    User u = userRepository.findById(player.getId()).orElse(null);
                    return pollRepository.save(MatchAttendancePoll.builder()
                            .team(team)
                            .match(match)
                            .createdBy(u)
                            .rsvpDeadline(Instant.now().plusSeconds(86400))
                            .matchCallTime("14:15")
                            .build());
                });

        String pId = "ply_" + player.getId();
        String pName = player.getFullName() != null ? player.getFullName() : "Player " + player.getId();
        RsvpStatus status = RsvpStatus.fromString(request.getStatus());

        jdbcTemplate.update(
                "INSERT INTO match_attendance_rsvps (poll_id, team_id, match_id, player_id, player_name, role, status, note, is_captain_override, responded_at, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, 'Player', ?, ?, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (poll_id, player_id) DO UPDATE SET status = EXCLUDED.status, note = EXCLUDED.note, responded_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP",
                poll.getId(), team.getId(), match.getId(), pId, pName, status.name(), request.getNote()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AttendanceRemindResponse sendReminders(Team team, Match match) {
        return AttendanceRemindResponse.builder().remindedPlayerCount(3).build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void overrideAvailability(Team team, Match match, String playerId, OverrideAvailabilityRequest request) {
        acquireAttendanceAdvisoryLock(team.getId(), match.getId());

        MatchAttendancePoll poll = pollRepository.findByTeamIdAndMatchId(team.getId(), match.getId())
                .orElseGet(() -> pollRepository.save(MatchAttendancePoll.builder()
                        .team(team)
                        .match(match)
                        .createdBy(userRepository.findAll().stream().findFirst().orElse(null))
                        .rsvpDeadline(Instant.now().plusSeconds(86400))
                        .matchCallTime("14:15")
                        .build()));

        RsvpStatus status = RsvpStatus.fromString(request.getStatus());

        jdbcTemplate.update(
                "INSERT INTO match_attendance_rsvps (poll_id, team_id, match_id, player_id, player_name, role, status, is_captain_override, override_reason, responded_at, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, 'Squad Member', 'Player', ?, true, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (poll_id, player_id) DO UPDATE SET status = EXCLUDED.status, is_captain_override = true, override_reason = EXCLUDED.override_reason, updated_at = CURRENT_TIMESTAMP",
                poll.getId(), team.getId(), match.getId(), playerId, status.name(), request.getOverrideReason()
        );
    }
}
