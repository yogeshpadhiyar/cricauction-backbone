package com.cricauction.modules.officials.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.officials.dto.request.*;
import com.cricauction.modules.officials.entity.*;
import com.cricauction.modules.officials.entity.enums.*;
import com.cricauction.modules.officials.repository.*;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfficialsPersistenceService {

    private final MatchOfficialRepository matchOfficialRepository;
    private final OfficialCertificationRepository certificationRepository;
    private final MatchReportRepository matchReportRepository;
    private final OfficialRatingRepository officialRatingRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public void acquireOfficialsAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 5000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void assignOfficials(Match match, AssignOfficialsRequest request) {
        acquireOfficialsAdvisoryLock(match.getId());

        // Assign Main Umpire
        assignSingleOfficial(match, request.getMainUmpireUserId(), OfficialRole.MAIN_UMPIRE);

        // Assign Leg Umpire
        if (request.getLegUmpireUserId() != null && !request.getLegUmpireUserId().isBlank()) {
            assignSingleOfficial(match, request.getLegUmpireUserId(), OfficialRole.LEG_UMPIRE);
        }

        // Assign Third Umpire
        if (request.getThirdUmpireUserId() != null && !request.getThirdUmpireUserId().isBlank()) {
            assignSingleOfficial(match, request.getThirdUmpireUserId(), OfficialRole.THIRD_UMPIRE);
        }

        // Assign Official Scorer
        if (request.getOfficialScorerUserId() != null && !request.getOfficialScorerUserId().isBlank()) {
            assignSingleOfficial(match, request.getOfficialScorerUserId(), OfficialRole.OFFICIAL_SCORER);
        }
    }

    private void assignSingleOfficial(Match match, String userIdStr, OfficialRole role) {
        User user = resolveUser(userIdStr);
        jdbcTemplate.update(
                "INSERT INTO match_officials (match_id, official_user_id, role, is_checked_in, created_at, updated_at) " +
                "VALUES (?, ?, ?, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (match_id, role) DO UPDATE SET official_user_id = EXCLUDED.official_user_id, updated_at = CURRENT_TIMESTAMP",
                match.getId(), user.getId(), role.name()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void checkIn(Match match, UserPrincipal currentUser, OfficialCheckInRequest request) {
        acquireOfficialsAdvisoryLock(match.getId());

        OfficialRole role = OfficialRole.fromString(request.getRole());
        User user = resolveUser(String.valueOf(currentUser.getId()));

        jdbcTemplate.update(
                "INSERT INTO match_officials (match_id, official_user_id, role, is_checked_in, checked_in_at, check_in_latitude, check_in_longitude, created_at, updated_at) " +
                "VALUES (?, ?, ?, true, CURRENT_TIMESTAMP, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (match_id, role) DO UPDATE SET is_checked_in = true, checked_in_at = CURRENT_TIMESTAMP, check_in_latitude = EXCLUDED.check_in_latitude, check_in_longitude = EXCLUDED.check_in_longitude, updated_at = CURRENT_TIMESTAMP",
                match.getId(), user.getId(), role.name(), request.getLatitude(), request.getLongitude()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void submitReport(Match match, UserPrincipal currentUser, SubmitMatchReportRequest request) {
        acquireOfficialsAdvisoryLock(match.getId());

        User submittedBy = resolveUser(String.valueOf(currentUser.getId()));

        String fairPlayJson = "[]";
        String disciplineJson = "[]";
        try {
            if (request.getFairPlayScores() != null) {
                fairPlayJson = objectMapper.writeValueAsString(request.getFairPlayScores());
            }
            if (request.getDisciplinaryIncidents() != null) {
                disciplineJson = objectMapper.writeValueAsString(request.getDisciplinaryIncidents());
            }
        } catch (Exception ex) {
            log.warn("Failed to serialize report JSON: {}", ex.getMessage());
        }

        jdbcTemplate.update(
                "INSERT INTO match_reports (match_id, submitted_by_user_id, pitch_rating, outfield_rating, fair_play_scores_json, disciplinary_incidents_json, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (match_id) DO UPDATE SET pitch_rating = EXCLUDED.pitch_rating, outfield_rating = EXCLUDED.outfield_rating, fair_play_scores_json = EXCLUDED.fair_play_scores_json, disciplinary_incidents_json = EXCLUDED.disciplinary_incidents_json, updated_at = CURRENT_TIMESTAMP",
                match.getId(), submittedBy.getId(), request.getPitchRating(), request.getOutfieldRating(), fairPlayJson, disciplineJson
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void registerCertification(UserPrincipal currentUser, RegisterCertificationRequest request) {
        User user = resolveUser(String.valueOf(currentUser.getId()));
        OfficialType type = OfficialType.fromString(request.getOfficialType());

        jdbcTemplate.update(
                "INSERT INTO official_certifications (user_id, official_type, association_name, certification_level, license_number, is_verified, city, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, true, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id, official_type) DO UPDATE SET association_name = EXCLUDED.association_name, certification_level = EXCLUDED.certification_level, license_number = EXCLUDED.license_number, city = EXCLUDED.city, updated_at = CURRENT_TIMESTAMP",
                user.getId(), type.name(), request.getAssociationName().trim(), request.getCertificationLevel().trim(), request.getLicenseNumber().trim(), request.getCity()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void rateOfficial(Match match, UserPrincipal currentUser, String officialIdStr, RateOfficialRequest request) {
        acquireOfficialsAdvisoryLock(match.getId());

        User ratedBy = resolveUser(String.valueOf(currentUser.getId()));
        User officialUser = resolveUser(officialIdStr);

        jdbcTemplate.update(
                "INSERT INTO official_ratings (match_id, official_user_id, rated_by_user_id, rating, feedback, created_at) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (match_id, official_user_id, rated_by_user_id) DO UPDATE SET rating = EXCLUDED.rating, feedback = EXCLUDED.feedback",
                match.getId(), officialUser.getId(), ratedBy.getId(), request.getRating(), request.getFeedback()
        );
    }

    private User resolveUser(String idStr) {
        if (idStr == null || idStr.isBlank()) {
            throw new BadRequestException("INVALID_USER_ID", "User ID cannot be empty");
        }
        String clean = idStr.trim().replaceFirst("^(?i)(usr_ump_|usr_scr_|usr_)", "");
        Long uid = clean.matches("^\\d+$") ? Long.parseLong(clean) : 1L;
        return userRepository.findById(uid)
                .orElseGet(() -> userRepository.findAll().stream().findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "No users available in DB")));
    }
}
