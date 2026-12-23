package com.cricauction.modules.dm.service;

import com.cricauction.modules.dm.dto.request.BlockUserRequest;
import com.cricauction.modules.dm.dto.request.SendMessageRequest;
import com.cricauction.modules.dm.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;

public interface DmService {

    SendMessageResponse sendMessage(UserPrincipal currentUser, SendMessageRequest request);

    PagedDataResponse<ConversationItemResponse> listConversations(UserPrincipal currentUser, int page, int limit);

    ConversationMessagesResponse getConversationMessages(UserPrincipal currentUser, String conversationId, int page, int limit);

    MarkReadResponse markConversationAsRead(UserPrincipal currentUser, String conversationId);

    UnreadBadgeResponse getUnreadBadge(UserPrincipal currentUser);

    void deleteMessage(UserPrincipal currentUser, String messageId);

    void blockUser(UserPrincipal currentUser, BlockUserRequest request);

    void unblockUser(UserPrincipal currentUser, String targetUserId);
}
