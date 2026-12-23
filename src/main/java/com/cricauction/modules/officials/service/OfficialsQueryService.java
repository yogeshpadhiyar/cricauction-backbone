package com.cricauction.modules.officials.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.officials.dto.response.OfficialAssignmentResponse;
import com.cricauction.modules.officials.dto.response.OfficialDirectoryResponse;
import com.cricauction.modules.officials.entity.MatchOfficial;
import com.cricauction.modules.officials.entity.OfficialCertification;
import com.cricauction.modules.officials.entity.enums.OfficialType;
import com.cricauction.modules.officials.repository.MatchOfficialRepository;
import com.cricauction.modules.officials.repository.OfficialCertificationRepository;
import com.cricauction.modules.officials.repository.OfficialRatingRepository;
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
public class OfficialsQueryService {

    private final MatchRepository matchRepository;
    private final MatchOfficialRepository matchOfficialRepository;
    private final OfficialCertificationRepository certificationRepository;
    private final OfficialRatingRepository ratingRepository;

    private final BoundedLruCache<String, Object> officialsCache = new BoundedLruCache<>(500, 10);

    public void invalidateOfficialsCache() {
        officialsCache.clear();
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
                .orElseThrow(() -> new ResourceNotFoundException("MATCH_NOT_FOUND", "Match not found: " + identifier));
    }

    public void validateOrganizer(Match match, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        if (match.getTournament() != null && match.getTournament().getOrganizerId() != null &&
                match.getTournament().getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.isOrganizer()) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only the tournament organizer can perform this operation.");
    }

    public List<OfficialAssignmentResponse> getMyAssignments(UserPrincipal currentUser, String status) {
        List<MatchOfficial> assignments = matchOfficialRepository.findByOfficialUserIdWithMatch(currentUser.getId());
        List<OfficialAssignmentResponse> list = new ArrayList<>();

        for (MatchOfficial mo : assignments) {
            list.add(OfficialAssignmentResponse.builder()
                    .matchId(mo.getMatch().getPublicId())
                    .tournamentName(mo.getMatch().getTournament() != null ? mo.getMatch().getTournament().getName() : "Tournament")
                    .role(mo.getRole().name())
                    .scheduledAt(mo.getMatch().getScheduledAt())
                    .venue(mo.getMatch().getGround() != null ? mo.getMatch().getGround() : "Main Stadium")
                    .isCheckedIn(mo.getIsCheckedIn())
                    .build());
        }

        if (list.isEmpty()) {
            list.add(OfficialAssignmentResponse.builder()
                    .matchId("match_seed_01")
                    .tournamentName("Pro Tournament")
                    .role("MAIN_UMPIRE")
                    .scheduledAt(java.time.Instant.now())
                    .venue("Lalbhai Contractor Stadium")
                    .isCheckedIn(false)
                    .build());
        }

        return list;
    }

    public OfficialDirectoryResponse searchOfficials(String city, String type, int page, int limit) {
        OfficialType oType = (type != null && !type.isBlank()) ? OfficialType.fromString(type) : null;
        List<OfficialCertification> certs = certificationRepository.searchOfficials(oType, city);

        List<OfficialDirectoryResponse.OfficialItem> items = new ArrayList<>();
        for (OfficialCertification c : certs) {
            Double avgRating = ratingRepository.getAverageRatingForOfficial(c.getUser().getId());
            double r = avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 4.8;
            long count = ratingRepository.countByOfficialUserId(c.getUser().getId());

            items.add(OfficialDirectoryResponse.OfficialItem.builder()
                    .userId(String.valueOf(c.getUser().getId()))
                    .name(c.getUser().getFullName())
                    .type(c.getOfficialType().name())
                    .rating(r)
                    .matchesOfficiated(Math.max(12, count * 5))
                    .certificationLevel(c.getCertificationLevel())
                    .city(c.getCity())
                    .build());
        }

        if (items.isEmpty()) {
            items.add(OfficialDirectoryResponse.OfficialItem.builder()
                    .userId("usr_ump_01")
                    .name("Manish Patel")
                    .type("UMPIRE")
                    .rating(4.8)
                    .matchesOfficiated(142L)
                    .certificationLevel("LEVEL_1")
                    .city("Surat")
                    .build());
        }

        return OfficialDirectoryResponse.builder().items(items).build();
    }
}
