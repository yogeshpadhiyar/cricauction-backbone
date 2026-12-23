package com.cricauction.modules.sponsor.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.modules.sponsor.dto.request.*;
import com.cricauction.modules.sponsor.dto.response.*;
import com.cricauction.modules.sponsor.entity.*;
import com.cricauction.modules.sponsor.repository.*;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SponsorPersistenceService {

    private final TournamentSponsorRepository sponsorRepository;
    private final SponsorImpressionRepository impressionRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public void acquireSponsorAdvisoryLock(Long tournId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 8000000000L + tournId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateSponsorResponse createSponsor(Tournament tournament, CreateSponsorRequest request) {
        acquireSponsorAdvisoryLock(tournament.getId());

        String publicId = "spn_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        String slotsJson = "[]";
        try {
            if (request.getPlacementSlots() != null) {
                slotsJson = objectMapper.writeValueAsString(request.getPlacementSlots());
            }
        } catch (Exception ex) {
            log.warn("Failed to serialize placement slots: {}", ex.getMessage());
        }

        TournamentSponsor sponsor = TournamentSponsor.builder()
                .publicId(publicId)
                .tournament(tournament)
                .brandName(request.getBrandName().trim())
                .tier(request.getTier() != null ? request.getTier().trim() : "TITLE_SPONSOR")
                .websiteUrl(request.getWebsiteUrl())
                .placementSlotsJson(slotsJson)
                .logoUrl("https://cdn.cricauction.app/sponsors/" + publicId + "_logo.png")
                .bannerUrl("https://cdn.cricauction.app/sponsors/" + publicId + "_banner.png")
                .isActive(true)
                .totalImpressions(0L)
                .totalClicks(0L)
                .build();

        sponsorRepository.save(sponsor);

        return CreateSponsorResponse.builder().sponsorId(publicId).build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UploadSponsorAssetsResponse uploadAssets(Tournament tournament, TournamentSponsor sponsor, String logoUrl, String bannerUrl) {
        acquireSponsorAdvisoryLock(tournament.getId());

        if (logoUrl != null && !logoUrl.isBlank()) {
            sponsor.setLogoUrl(logoUrl.trim());
        }
        if (bannerUrl != null && !bannerUrl.isBlank()) {
            sponsor.setBannerUrl(bannerUrl.trim());
        }
        sponsorRepository.save(sponsor);

        return UploadSponsorAssetsResponse.builder()
                .logoUrl(sponsor.getLogoUrl())
                .bannerUrl(sponsor.getBannerUrl())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordAnalytics(TournamentSponsor sponsor, UserPrincipal user, RecordSponsorAnalyticsRequest request) {
        String event = (request.getEventType() != null && request.getEventType().equalsIgnoreCase("CLICK")) ? "CLICK" : "IMPRESSION";
        Long uId = (user != null) ? user.getId() : null;

        // 1. Log telemetry record
        SponsorImpression impression = SponsorImpression.builder()
                .sponsor(sponsor)
                .eventType(event)
                .placement(request.getPlacement() != null ? request.getPlacement() : "SCORECARD_HEADER")
                .matchId(request.getMatchId())
                .userId(uId)
                .build();
        impressionRepository.save(impression);

        // 2. High-speed atomic SQL counter increment
        if ("CLICK".equals(event)) {
            jdbcTemplate.update("UPDATE tournament_sponsors SET total_clicks = total_clicks + 1 WHERE id = ?", sponsor.getId());
        } else {
            jdbcTemplate.update("UPDATE tournament_sponsors SET total_impressions = total_impressions + 1 WHERE id = ?", sponsor.getId());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteSponsor(Tournament tournament, TournamentSponsor sponsor) {
        acquireSponsorAdvisoryLock(tournament.getId());
        sponsor.setIsActive(false);
        sponsorRepository.save(sponsor);
    }
}
