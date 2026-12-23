package com.cricauction.modules.tournamentformat.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.tournamentformat.dto.request.*;
import com.cricauction.modules.tournamentformat.dto.response.*;
import com.cricauction.modules.tournamentformat.service.TournamentFormatService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 27: Multi-Stage Tournament Formats & Advanced Points Table", description = "Endpoints for stage setups, fixture generation, NRR points table, playoff brackets, and tie-breaker priority")
public class TournamentFormatController {

    private final TournamentFormatService formatService;

    /**
     * API 187: Configure Multi-Stage Tournament Structure
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/structure", "/tournaments/{id}/structure"})
    @Operation(summary = "API 187: Configure Multi-Stage Tournament Structure", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> configureStructure(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody ConfigureStructureRequest request) {
        formatService.configureStructure(currentUser, tournamentId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Tournament format and groups configured", null));
    }

    /**
     * API 188: Generate Automated Tournament Schedule (Fixtures Generator)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/fixtures/auto-generate", "/tournaments/{id}/fixtures/auto-generate"})
    @Operation(summary = "API 188: Generate Automated Tournament Schedule", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<AutoGenerateFixturesResponse>> autoGenerateFixtures(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody AutoGenerateFixturesRequest request) {
        AutoGenerateFixturesResponse response = formatService.autoGenerateFixtures(currentUser, tournamentId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response.getTotalMatchesCreated() + " league fixtures scheduled automatically", response));
    }

    /**
     * API 189: Get Group-Wise Standings & Advanced NRR Breakdown
     */
    @GetMapping({"/api/v1/tournaments/{id}/groups/{groupName}/standings", "/tournaments/{id}/groups/{groupName}/standings"})
    @Operation(summary = "API 189: Get Group-Wise Standings & Advanced NRR Breakdown")
    public ResponseEntity<ApiResponse<GroupStandingsResponse>> getGroupStandings(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @PathVariable("groupName") @NotBlank @Size(max = 100) String groupName) {
        GroupStandingsResponse response = formatService.getGroupStandings(currentUser, tournamentId, groupName);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 190: Calculate 'What If' NRR Scenario (Qualification Predictor)
     */
    @PostMapping({"/api/v1/tournaments/{id}/nrr/predictor", "/tournaments/{id}/nrr/predictor"})
    @Operation(summary = "API 190: Calculate 'What If' NRR Scenario")
    public ResponseEntity<ApiResponse<NrrPredictorResponse>> predictNrrScenario(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody NrrPredictorRequest request) {
        NrrPredictorResponse response = formatService.predictNrrScenario(currentUser, tournamentId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 191: Get Interactive Tournament Playoff Bracket Tree
     */
    @GetMapping({"/api/v1/tournaments/{id}/playoffs/bracket", "/tournaments/{id}/playoffs/bracket"})
    @Operation(summary = "API 191: Get Interactive Tournament Playoff Bracket Tree")
    public ResponseEntity<ApiResponse<PlayoffBracketResponse>> getPlayoffBracket(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        PlayoffBracketResponse response = formatService.getPlayoffBracket(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 192: Advance Playoff Winner to Next Bracket Slot
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/playoffs/advance", "/tournaments/{id}/playoffs/advance"})
    @Operation(summary = "API 192: Advance Playoff Winner to Next Bracket Slot", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> advancePlayoff(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody AdvancePlayoffRequest request) {
        formatService.advancePlayoff(currentUser, tournamentId, request);
        return ResponseEntity.ok(ApiResponse.success("Playoff winner seeded into next slot", null));
    }

    /**
     * API 193: Configure Custom Tie-Breaker Priority Order
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping({"/api/v1/tournaments/{id}/tie-breaker-rules", "/tournaments/{id}/tie-breaker-rules"})
    @Operation(summary = "API 193: Configure Custom Tie-Breaker Priority Order", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> configureTieBreakerRules(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody TieBreakerRulesRequest request) {
        formatService.configureTieBreakerRules(currentUser, tournamentId, request);
        return ResponseEntity.ok(ApiResponse.success("Tie-break rules updated", null));
    }

    /**
     * API 194: Recalculate Tournament Points Table
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/standings/recalculate", "/tournaments/{id}/standings/recalculate"})
    @Operation(summary = "API 194: Recalculate Tournament Points Table", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> recalculateStandings(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        formatService.recalculateStandings(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success("Standings reconciled successfully", null));
    }
}
