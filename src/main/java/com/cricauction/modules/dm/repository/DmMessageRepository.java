package com.cricauction.modules.dm.repository;

import com.cricauction.modules.dm.entity.DmMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface DmMessageRepository extends JpaRepository<DmMessage, Long> {

    Optional<DmMessage> findByPublicId(String publicId);

    @Query("SELECT m FROM DmMessage m WHERE m.conversation.id = :conversationId AND m.status <> 'DELETED' ORDER BY m.createdAt DESC")
    Page<DmMessage> findConversationMessages(@Param("conversationId") Long conversationId, Pageable pageable);

    @Query("SELECT COUNT(m) FROM DmMessage m WHERE m.conversation.id = :conversationId AND m.recipient.id = :recipientId AND m.status = 'DELIVERED'")
    long countUnreadInConversation(@Param("conversationId") Long conversationId, @Param("recipientId") Long recipientId);

    @Query("SELECT COUNT(m) FROM DmMessage m WHERE m.recipient.id = :recipientId AND m.status = 'DELIVERED'")
    long countTotalUnreadMessages(@Param("recipientId") Long recipientId);

    @Query("SELECT COUNT(DISTINCT m.conversation.id) FROM DmMessage m WHERE m.recipient.id = :recipientId AND m.status = 'DELIVERED'")
    long countUnreadConversations(@Param("recipientId") Long recipientId);

    @Modifying
    @Query("UPDATE DmMessage m SET m.status = 'READ', m.readAt = :readAt, m.updatedAt = :readAt " +
           "WHERE m.conversation.id = :conversationId AND m.recipient.id = :recipientId AND m.status = 'DELIVERED'")
    int markConversationAsRead(@Param("conversationId") Long conversationId, @Param("recipientId") Long recipientId, @Param("readAt") Instant readAt);
}
