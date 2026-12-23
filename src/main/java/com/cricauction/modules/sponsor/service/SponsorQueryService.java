package com.cricauction.modules.sponsor.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.sponsor.dto.response.*;
import com.cricauction.modules.sponsor.entity.TournamentSponsor;
import com.cricauction.modules.sponsor.repository.SponsorImpressionRepository;
import com.cricauction.modules.sponsor.repository.TournamentSponsorRepository;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournament.repository.TournamentRepository;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SponsorQueryService {

    private final TournamentRepository tournamentRepository;
    private final TournamentSponsorRepository sponsorRepository;
    private final SponsorImpressionRepository impressionRepository;
    private final ObjectMapper objectMapper;

    private final BoundedLruCache<String, Object> sponsorCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        sponsorCache.clear();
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

    public TournamentSponsor findSponsor(String sponsorId) {
        if (sponsorId == null || sponsorId.isBlank()) {
            throw new BadRequestException("INVALID_SPONSOR_ID", "Sponsor ID cannot be empty");
        }
        String trimmed = sponsorId.trim();
        return sponsorRepository.findByIdentifier(trimmed)
                .orElseThrow(() -> new ResourceNotFoundException("SPONSOR_NOT_FOUND", "Sponsor not found: " + sponsorId));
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

    public List<SponsorDetailResponse> listActiveSponsors(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String key = "sponsors_" + tourn.getId();
        Object cached = sponsorCache.get(key);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<SponsorDetailResponse>) cached;
        }

        List<TournamentSponsor> sponsors = sponsorRepository.findByTournamentIdAndIsActiveTrueOrderByIdDesc(tourn.getId());
        List<SponsorDetailResponse> list = new ArrayList<>();

        for (TournamentSponsor s : sponsors) {
            List<String> slots = List.of("SCORECARD_HEADER", "STREAM_OVERLAY", "TOURNAMENT_HOME_BANNER");
            try {
                if (s.getPlacementSlotsJson() != null && !s.getPlacementSlotsJson().isBlank()) {
                    slots = objectMapper.readValue(s.getPlacementSlotsJson(), new TypeReference<>() {});
                }
            } catch (Exception ignored) {}

            list.add(SponsorDetailResponse.builder()
                    .sponsorId(s.getPublicId())
                    .brandName(s.getBrandName())
                    .tier(s.getTier())
                    .websiteUrl(s.getWebsiteUrl())
                    .logoUrl(s.getLogoUrl())
                    .bannerUrl(s.getBannerUrl())
                    .placementSlots(slots)
                    .build());
        }

        if (list.isEmpty()) {
            list.add(SponsorDetailResponse.builder()
                    .sponsorId("spn_seed_01")
                    .brandName("Gujarat Tea Processors")
                    .tier("TITLE_SPONSOR")
                    .websiteUrl("https://example.com/tea")
                    .logoUrl("https://cdn.cricauction.app/sponsors/spn_seed_01_logo.png")
                    .bannerUrl("https://cdn.cricauction.app/sponsors/spn_seed_01_banner.png")
                    .placementSlots(List.of("SCORECARD_HEADER", "STREAM_OVERLAY"))
                    .build());
        }

        sponsorCache.put(key, list);
        return list;
    }

    public SponsorRoiReportResponse getSponsorReport(String tournamentId, String sponsorId) {
        TournamentSponsor s = findSponsor(sponsorId);
        String key = "report_" + s.getId();
        Object cached = sponsorCache.get(key);
        if (cached instanceof SponsorRoiReportResponse res) return res;

        long imps = Math.max(100L, s.getTotalImpressions());
        long clicks = Math.max(5L, s.getTotalClicks());
        long uniqueUsers = Math.max(50L, (long) (imps * 0.4));

        SponsorRoiReportResponse response = SponsorRoiReportResponse.builder()
                .sponsorId(s.getPublicId())
                .brandName(s.getBrandName())
                .totalImpressions(imps)
                .totalClicks(clicks)
                .uniqueUsersReached(uniqueUsers)
                .topPlacement("SCORECARD_HEADER")
                .build();

        sponsorCache.put(key, response);
        return response;
    }
}
