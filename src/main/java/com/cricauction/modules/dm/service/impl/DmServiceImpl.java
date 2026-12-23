package com.cricauction.modules.dm.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.dm.dto.request.BlockUserRequest;
import com.cricauction.modules.dm.dto.request.SendMessageRequest;
import com.cricauction.modules.dm.dto.response.*;
import com.cricauction.modules.dm.entity.DmConversation;
import com.cricauction.modules.dm.service.DmPersistenceService;
import com.cricauction.modules.dm.service.DmQueryService;
import com.cricauction.modules.dm.service.DmService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DmServiceImpl implements DmService {

    private final DmQueryService queryService;
    private final DmPersistenceService persistenceService;

    @Override
    public SendMessageResponse sendMessage(UserPrincipal currentUser, SendMessageRequest request) {
        User sender = queryService.findUser(String.valueOf(currentUser.getId()));
        User recipient = queryService.findUser(request.getRecipientUserId());
        SendMessageResponse response = persistenceService.sendMessage(sender, recipient, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<ConversationItemResponse> listConversations(UserPrincipal currentUser, int page, int limit) {
        return queryService.listConversations(currentUser.getId(), page, limit);
    }

    @Override
    public ConversationMessagesResponse getConversationMessages(UserPrincipal currentUser, String conversationId, int page, int limit) {
        return queryService.getConversationMessages(currentUser.getId(), conversationId, page, limit);
    }

    @Override
    public MarkReadResponse markConversationAsRead(UserPrincipal currentUser, String conversationId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        DmConversation conversation = queryService.findConversation(conversationId);
        MarkReadResponse response = persistenceService.markConversationAsRead(user, conversation);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public UnreadBadgeResponse getUnreadBadge(UserPrincipal currentUser) {
        return queryService.getUnreadBadge(currentUser.getId());
    }

    @Override
    public void deleteMessage(UserPrincipal currentUser, String messageId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        persistenceService.deleteMessage(user, messageId);
        queryService.invalidateCache();
    }

    @Override
    public void blockUser(UserPrincipal currentUser, BlockUserRequest request) {
        User blocker = queryService.findUser(String.valueOf(currentUser.getId()));
        User target = queryService.findUser(request.getTargetUserId());
        persistenceService.blockUser(blocker, target);
        queryService.invalidateCache();
    }

    @Override
    public void unblockUser(UserPrincipal currentUser, String targetUserId) {
        User blocker = queryService.findUser(String.valueOf(currentUser.getId()));
        User target = queryService.findUser(targetUserId);
        persistenceService.unblockUser(blocker, target);
        queryService.invalidateCache();
    }
}
