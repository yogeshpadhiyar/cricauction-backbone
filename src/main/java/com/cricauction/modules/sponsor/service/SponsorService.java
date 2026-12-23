package com.cricauction.modules.sponsor.service;

import com.cricauction.modules.sponsor.dto.request.*;
import com.cricauction.modules.sponsor.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface SponsorService {

    /**
     * API 200: Create Tournament Sponsor Tier & Listing
     */
    CreateSponsorResponse createSponsor(UserPrincipal currentUser, String tournamentId, CreateSponsorRequest request);

    /**
     * API 201: Upload Sponsor Brand Assets (Logos & Banners)
     */
    UploadSponsorAssetsResponse uploadAssets(UserPrincipal currentUser, String tournamentId, String sponsorId, String logoUrl, String bannerUrl);

    /**
     * API 202: List Active Tournament Sponsors
     */
    List<SponsorDetailResponse> listActiveSponsors(UserPrincipal currentUser, String tournamentId);

    /**
     * API 203: Record Sponsor Impression / Click
     */
    void recordAnalytics(UserPrincipal currentUser, String sponsorId, RecordSponsorAnalyticsRequest request);

    /**
     * API 204: Get Sponsor ROI & Performance Report
     */
    SponsorRoiReportResponse getSponsorReport(UserPrincipal currentUser, String tournamentId, String sponsorId);

    /**
     * API 205: Remove / Deactivate Sponsor
     */
    void deleteSponsor(UserPrincipal currentUser, String tournamentId, String sponsorId);
}
