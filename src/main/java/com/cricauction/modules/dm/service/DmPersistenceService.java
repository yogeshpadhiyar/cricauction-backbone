package com.cricauction.modules.dm.service;

import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.dm.dto.request.SendMessageRequest;
import com.cricauction.modules.dm.dto.response.MarkReadResponse;
import com.cricauction.modules.dm.dto.response.SendMessageResponse;
import com.cricauction.modules.dm.entity.DmBlockedUser;
import com.cricauction.modules.dm.entity.DmConversation;
import com.cricauction.modules.dm.entity.DmMessage;
import com.cricauction.modules.dm.repository.DmBlockedUserRepository;
import com.cricauction.modules.dm.repository.DmConversationRepository;
import com.cricauction.modules.dm.repository.DmMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DmPersistenceService {

    private final DmConversationRepository conversationRepository;
    private final DmMessageRepository messageRepository;
    private final DmBlockedUserRepository blockedUserRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireDmAdvisoryLock(Long lockKey) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 18000000000L + Math.abs(lockKey)), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SendMessageResponse sendMessage(User sender, User recipient, SendMessageRequest request) {
        if (sender.getId().equals(recipient.getId())) {
            throw new ForbiddenException("SELF_MESSAGING_NOT_ALLOWED", "You cannot send messages to yourself.");
        }

        if (blockedUserRepository.existsByBlockerIdAndBlockedId(recipient.getId(), sender.getId())) {
            throw new ForbiddenException("USER_BLOCKED", "You cannot message this user because you are blocked.");
        }
        if (blockedUserRepository.existsByBlockerIdAndBlockedId(sender.getId(), recipient.getId())) {
            throw new ForbiddenException("USER_BLOCKED", "You have blocked this user. Unblock to send a message.");
        }

        long u1 = Math.min(sender.getId(), recipient.getId());
        long u2 = Math.max(sender.getId(), recipient.getId());
        long lockKey = u1 * 1000000L + (u2 % 1000000L);
        acquireDmAdvisoryLock(lockKey);

        User firstUser = sender.getId().equals(u1) ? sender : recipient;
        User secondUser = sender.getId().equals(u2) ? sender : recipient;

        DmConversation conversation = conversationRepository.findByUserPair(u1, u2)
                .orElseGet(() -> {
                    String convPublicId = "conv_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
                    DmConversation newConv = DmConversation.builder()
                            .publicId(convPublicId)
                            .user1(firstUser)
                            .user2(secondUser)
                            .lastMessageText(request.getText().trim())
                            .lastMessageAt(Instant.now())
                            .lastMessageSender(sender)
                            .build();
                    return conversationRepository.save(newConv);
                });

        Instant now = Instant.now();
        String messagePublicId = "msg_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        DmMessage message = DmMessage.builder()
                .publicId(messagePublicId)
                .conversation(conversation)
                .sender(sender)
                .recipient(recipient)
                .text(request.getText().trim())
                .attachmentType(request.getAttachmentType())
                .attachmentUrl(request.getAttachmentUrl())
                .status("DELIVERED")
                .createdAt(now)
                .updatedAt(now)
                .build();

        DmMessage savedMessage = messageRepository.save(message);

        conversation.setLastMessageText(savedMessage.getText());
        conversation.setLastMessageAt(now);
        conversation.setLastMessageSender(sender);
        conversationRepository.save(conversation);

        return SendMessageResponse.builder()
                .messageId(savedMessage.getPublicId())
                .conversationId(conversation.getPublicId())
                .text(savedMessage.getText())
                .sentAt(savedMessage.getCreatedAt())
                .status(savedMessage.getStatus())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MarkReadResponse markConversationAsRead(User user, DmConversation conversation) {
        acquireDmAdvisoryLock(conversation.getId());
        messageRepository.markConversationAsRead(conversation.getId(), user.getId(), Instant.now());
        return MarkReadResponse.builder().unreadCount(0).build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteMessage(User user, String messageId) {
        DmMessage message = messageRepository.findByPublicId(messageId.trim())
                .orElseThrow(() -> new ResourceNotFoundException("MESSAGE_NOT_FOUND", "Message not found: " + messageId));

        if (!message.getSender().getId().equals(user.getId())) {
            throw new ForbiddenException("FORBIDDEN", "Only the sender can unsend this message.");
        }

        acquireDmAdvisoryLock(message.getConversation().getId());
        message.setStatus("DELETED");
        message.setText("This message was deleted.");
        message.setUpdatedAt(Instant.now());
        messageRepository.save(message);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void blockUser(User blocker, User target) {
        if (blocker.getId().equals(target.getId())) {
            throw new ForbiddenException("SELF_BLOCK_NOT_ALLOWED", "You cannot block yourself.");
        }
        long lockKey = blocker.getId() * 1000000L + (target.getId() % 1000000L);
        acquireDmAdvisoryLock(lockKey);

        if (!blockedUserRepository.existsByBlockerIdAndBlockedId(blocker.getId(), target.getId())) {
            DmBlockedUser block = DmBlockedUser.builder()
                    .blocker(blocker)
                    .blocked(target)
                    .build();
            blockedUserRepository.save(block);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void unblockUser(User blocker, User target) {
        long lockKey = blocker.getId() * 1000000L + (target.getId() % 1000000L);
        acquireDmAdvisoryLock(lockKey);
        blockedUserRepository.deleteByBlockerAndBlocked(blocker.getId(), target.getId());
    }
}
