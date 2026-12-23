package com.cricauction.modules.sponsor.service.impl;

import com.cricauction.modules.sponsor.dto.request.*;
import com.cricauction.modules.sponsor.dto.response.*;
import com.cricauction.modules.sponsor.entity.TournamentSponsor;
import com.cricauction.modules.sponsor.service.SponsorPersistenceService;
import com.cricauction.modules.sponsor.service.SponsorQueryService;
import com.cricauction.modules.sponsor.service.SponsorService;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SponsorServiceImpl implements SponsorService {

    private final SponsorQueryService queryService;
    private final SponsorPersistenceService persistenceService;

    @Override
    public CreateSponsorResponse createSponsor(UserPrincipal currentUser, String tournamentId, CreateSponsorRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        CreateSponsorResponse response = persistenceService.createSponsor(tourn, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public UploadSponsorAssetsResponse uploadAssets(UserPrincipal currentUser, String tournamentId, String sponsorId, String logoUrl, String bannerUrl) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        TournamentSponsor sponsor = queryService.findSponsor(sponsorId);
        UploadSponsorAssetsResponse response = persistenceService.uploadAssets(tourn, sponsor, logoUrl, bannerUrl);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public List<SponsorDetailResponse> listActiveSponsors(UserPrincipal currentUser, String tournamentId) {
        return queryService.listActiveSponsors(tournamentId);
    }

    @Override
    public void recordAnalytics(UserPrincipal currentUser, String sponsorId, RecordSponsorAnalyticsRequest request) {
        TournamentSponsor sponsor = queryService.findSponsor(sponsorId);
        persistenceService.recordAnalytics(sponsor, currentUser, request);
        queryService.invalidateCache();
    }

    @Override
    public SponsorRoiReportResponse getSponsorReport(UserPrincipal currentUser, String tournamentId, String sponsorId) {
        return queryService.getSponsorReport(tournamentId, sponsorId);
    }

    @Override
    public void deleteSponsor(UserPrincipal currentUser, String tournamentId, String sponsorId) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        TournamentSponsor sponsor = queryService.findSponsor(sponsorId);
        persistenceService.deleteSponsor(tourn, sponsor);
        queryService.invalidateCache();
    }
}
