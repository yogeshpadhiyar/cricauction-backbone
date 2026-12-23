package com.cricauction.modules.dm.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.dm.dto.response.*;
import com.cricauction.modules.dm.entity.DmConversation;
import com.cricauction.modules.dm.entity.DmMessage;
import com.cricauction.modules.dm.repository.DmBlockedUserRepository;
import com.cricauction.modules.dm.repository.DmConversationRepository;
import com.cricauction.modules.dm.repository.DmMessageRepository;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DmQueryService {

    private final DmConversationRepository conversationRepository;
    private final DmMessageRepository messageRepository;
    private final DmBlockedUserRepository blockedUserRepository;
    private final UserRepository userRepository;

    private final BoundedLruCache<String, Object> dmCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        dmCache.clear();
    }

    public User findUser(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_USER_ID", "User identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(usr_)", "");
        if (clean.matches("^\\d+$")) {
            return userRepository.findById(Long.parseLong(clean))
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
        }
        return userRepository.findByEmail(identifier.trim())
                .or(() -> userRepository.findByMobile(identifier.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
    }

    public DmConversation findConversation(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_CONVERSATION_ID", "Conversation identifier cannot be empty.");
        }
        return conversationRepository.findByPublicId(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("CONVERSATION_NOT_FOUND", "Conversation not found: " + identifier));
    }

    public boolean isUserBlocked(Long blockerId, Long blockedId) {
        return blockedUserRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId);
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<ConversationItemResponse> listConversations(Long currentUserId, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 20 : limit;

        String cacheKey = "convs:" + currentUserId + ":" + page + ":" + limit;
        Object cached = dmCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<ConversationItemResponse>) cached;
        }

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize);
        Page<DmConversation> conversationsPage = conversationRepository.findMyConversations(currentUserId, pageRequest);

        List<ConversationItemResponse> items = conversationsPage.getContent().stream().map(c -> {
            boolean isUser1 = c.getUser1().getId().equals(currentUserId);
            User other = isUser1 ? c.getUser2() : c.getUser1();

            long unread = messageRepository.countUnreadInConversation(c.getId(), currentUserId);

            boolean isFromMe = c.getLastMessageSender() != null && c.getLastMessageSender().getId().equals(currentUserId);

            return ConversationItemResponse.builder()
                    .conversationId(c.getPublicId())
                    .participant(ConversationItemResponse.ParticipantDto.builder()
                            .userId("usr_" + other.getId())
                            .name(other.getFullName())
                            .photo(other.getProfilePhotoUrl())
                            .build())
                    .lastMessage(ConversationItemResponse.LastMessageDto.builder()
                            .text(c.getLastMessageText())
                            .sentAt(c.getLastMessageAt())
                            .isFromMe(isFromMe)
                            .build())
                    .unreadCount(unread)
                    .build();
        }).collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(conversationsPage.getTotalElements())
                .totalPages(conversationsPage.getTotalPages())
                .hasNext(conversationsPage.hasNext())
                .build();

        PagedDataResponse<ConversationItemResponse> result = PagedDataResponse.<ConversationItemResponse>builder()
                .items(items)
                .pagination(pagination)
                .build();

        dmCache.put(cacheKey, result);
        return result;
    }

    public ConversationMessagesResponse getConversationMessages(Long currentUserId, String conversationId, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 30 : limit;

        DmConversation conversation = findConversation(conversationId);
        boolean isParticipant = conversation.getUser1().getId().equals(currentUserId) || conversation.getUser2().getId().equals(currentUserId);
        if (!isParticipant) {
            throw new ForbiddenException("FORBIDDEN", "You are not a participant in this conversation.");
        }

        String cacheKey = "msgs:" + conversation.getId() + ":" + currentUserId + ":" + page + ":" + limit;
        Object cached = dmCache.get(cacheKey);
        if (cached instanceof ConversationMessagesResponse msgsResponse) {
            return msgsResponse;
        }

        User other = conversation.getUser1().getId().equals(currentUserId) ? conversation.getUser2() : conversation.getUser1();

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize);
        Page<DmMessage> messagesPage = messageRepository.findConversationMessages(conversation.getId(), pageRequest);

        List<ConversationMessagesResponse.MessageItemDto> items = messagesPage.getContent().stream().map(m ->
                ConversationMessagesResponse.MessageItemDto.builder()
                        .messageId(m.getPublicId())
                        .text(m.getText())
                        .isFromMe(m.getSender().getId().equals(currentUserId))
                        .sentAt(m.getCreatedAt())
                        .status(m.getStatus())
                        .build()
        ).collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(messagesPage.getTotalElements())
                .totalPages(messagesPage.getTotalPages())
                .hasNext(messagesPage.hasNext())
                .build();

        ConversationMessagesResponse response = ConversationMessagesResponse.builder()
                .conversationId(conversation.getPublicId())
                .participant(ConversationItemResponse.ParticipantDto.builder()
                        .userId("usr_" + other.getId())
                        .name(other.getFullName())
                        .photo(other.getProfilePhotoUrl())
                        .build())
                .items(items)
                .pagination(pagination)
                .build();

        dmCache.put(cacheKey, response);
        return response;
    }

    public UnreadBadgeResponse getUnreadBadge(Long currentUserId) {
        long unreadConvs = messageRepository.countUnreadConversations(currentUserId);
        long unreadMsgs = messageRepository.countTotalUnreadMessages(currentUserId);
        return UnreadBadgeResponse.builder()
                .unreadConversations(unreadConvs)
                .totalUnreadMessages(unreadMsgs)
                .build();
    }
}
