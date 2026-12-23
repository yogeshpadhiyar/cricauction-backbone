package com.cricauction.modules.dm.repository;

import com.cricauction.modules.dm.entity.DmConversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DmConversationRepository extends JpaRepository<DmConversation, Long> {

    Optional<DmConversation> findByPublicId(String publicId);

    @Query("SELECT c FROM DmConversation c WHERE " +
           "(c.user1.id = :userA AND c.user2.id = :userB) OR " +
           "(c.user1.id = :userB AND c.user2.id = :userA)")
    Optional<DmConversation> findByUserPair(@Param("userA") Long userA, @Param("userB") Long userB);

    @Query("SELECT c FROM DmConversation c WHERE c.user1.id = :userId OR c.user2.id = :userId ORDER BY c.lastMessageAt DESC NULLS LAST")
    Page<DmConversation> findMyConversations(@Param("userId") Long userId, Pageable pageable);
}
