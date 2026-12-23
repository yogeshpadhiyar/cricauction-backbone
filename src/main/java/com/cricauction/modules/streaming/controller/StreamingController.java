package com.cricauction.modules.streaming.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.modules.streaming.dto.request.StartStreamRequest;
import com.cricauction.modules.streaming.dto.response.*;
import com.cricauction.modules.streaming.service.StreamingService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@Tag(name = "Module 18: Live Match Streaming", description = "Endpoints for initiating, managing, and viewing live cricket match RTMP/HLS streams and VOD replays")
public class StreamingController {

    private final StreamingService streamingService;

    /**
     * API 129: Start a Match Stream
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/stream/start", "/matches/{matchId}/stream/start"})
    @Operation(summary = "API 129: Start a Match Stream", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<StartStreamResponse>> startStream(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") String matchId,
            @Valid @RequestBody StartStreamRequest request) {
        StartStreamResponse response = streamingService.startStream(currentUser, matchId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Stream initiated", response));
    }

    /**
     * API 130: Get Live Stream Details
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/matches/{matchId}/stream", "/matches/{matchId}/stream"})
    @Operation(summary = "API 130: Get Live Stream Details", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<StreamDetailResponse>> getLiveStreamDetails(
            @PathVariable("matchId") String matchId) {
        StreamDetailResponse response = streamingService.getLiveStreamDetails(matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 131: End a Match Stream
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/stream/end", "/matches/{matchId}/stream/end"})
    @Operation(summary = "API 131: End a Match Stream", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<EndStreamResponse>> endStream(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") String matchId) {
        EndStreamResponse response = streamingService.endStream(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success("Stream ended", response));
    }

    /**
     * API 132: List Live & Recent Match Streams
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/streams", "/streams"})
    @Operation(summary = "API 132: List Live & Recent Match Streams", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<StreamItemResponse>>> searchStreams(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PagedDataResponse<StreamItemResponse> response = streamingService.searchStreams(status, city, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 133: Get Stream VOD (Replay)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/streams/{streamId}/replay", "/streams/{streamId}/replay"})
    @Operation(summary = "API 133: Get Stream VOD (Replay)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<StreamVodResponse>> getStreamVod(
            @PathVariable("streamId") String streamId) {
        StreamVodResponse response = streamingService.getStreamVod(streamId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
