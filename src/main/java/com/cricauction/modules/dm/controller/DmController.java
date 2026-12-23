package com.cricauction.modules.dm.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.dm.dto.request.BlockUserRequest;
import com.cricauction.modules.dm.dto.request.SendMessageRequest;
import com.cricauction.modules.dm.dto.response.*;
import com.cricauction.modules.dm.service.DmService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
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
@Tag(name = "Module 16: In-App Direct Messaging (DM)", description = "Endpoints for private 1-to-1 messaging, read receipts, unread counts, and user blocking")
public class DmController {

    private final DmService dmService;

    /**
     * API 111: Send a Direct Message
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/messages", "/messages"})
    @Operation(summary = "API 111: Send a Direct Message", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<SendMessageResponse>> sendMessage(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody SendMessageRequest request) {
        SendMessageResponse response = dmService.sendMessage(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Message sent", response));
    }

    /**
     * API 112: List My Conversations (Inbox)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/messages/conversations", "/messages/conversations"})
    @Operation(summary = "API 112: List My Conversations (Inbox)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<ConversationItemResponse>>> listConversations(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<ConversationItemResponse> response = dmService.listConversations(currentUser, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 113: Get Conversation Messages
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/messages/conversations/{conversationId}", "/messages/conversations/{conversationId}"})
    @Operation(summary = "API 113: Get Conversation Messages", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ConversationMessagesResponse>> getConversationMessages(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("conversationId") String conversationId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "30") int limit) {
        ConversationMessagesResponse response = dmService.getConversationMessages(currentUser, conversationId, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 114: Mark Conversation as Read
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/messages/conversations/{conversationId}/read", "/messages/conversations/{conversationId}/read"})
    @Operation(summary = "API 114: Mark Conversation as Read", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MarkReadResponse>> markConversationAsRead(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("conversationId") String conversationId) {
        MarkReadResponse response = dmService.markConversationAsRead(currentUser, conversationId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 115: Get Unread Message Count (Badge)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/messages/unread-count", "/messages/unread-count"})
    @Operation(summary = "API 115: Get Unread Message Count", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UnreadBadgeResponse>> getUnreadBadge(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        UnreadBadgeResponse response = dmService.getUnreadBadge(currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 116: Delete a Message (Unsend)
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/messages/{messageId}", "/messages/{messageId}"})
    @Operation(summary = "API 116: Delete a Message (Unsend)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> deleteMessage(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("messageId") String messageId) {
        dmService.deleteMessage(currentUser, messageId);
        return ResponseEntity.ok(ApiResponse.message("Message deleted"));
    }

    /**
     * API 117: Block a User (DM Context)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/messages/block", "/messages/block"})
    @Operation(summary = "API 117: Block a User", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> blockUser(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody BlockUserRequest request) {
        dmService.blockUser(currentUser, request);
        return ResponseEntity.ok(ApiResponse.message("User blocked. They can no longer message you."));
    }

    /**
     * API 118: Unblock a User
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/messages/block/{targetUserId}", "/messages/block/{targetUserId}"})
    @Operation(summary = "API 118: Unblock a User", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> unblockUser(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("targetUserId") String targetUserId) {
        dmService.unblockUser(currentUser, targetUserId);
        return ResponseEntity.ok(ApiResponse.message("User unblocked"));
    }
}
