package com.rafa.justmutuals.chat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
            select m from ChatMessage m
            where m.conversation.id = :cid and m.id > :afterId
            order by m.id asc
            """)
    List<ChatMessage> findAfter(@Param("cid") UUID conversationId, @Param("afterId") long afterId, Pageable page);

    @Query("select m from ChatMessage m where m.conversation.id = :cid order by m.id desc")
    List<ChatMessage> findLatest(@Param("cid") UUID conversationId, Pageable page);

    @Modifying
    @Query("""
            update ChatMessage m set m.readAt = :now
            where m.conversation.id = :cid and m.sender.id <> :me and m.readAt is null
            """)
    int markRead(@Param("cid") UUID conversationId, @Param("me") UUID me, @Param("now") Instant now);

    /** Devuelve filas [conversationId, numeroNoLeidos] para las conversaciones del usuario. */
    @Query("""
            select m.conversation.id, count(m) from ChatMessage m
            where m.sender.id <> :me and m.readAt is null
              and (m.conversation.userOne.id = :me or m.conversation.userTwo.id = :me)
            group by m.conversation.id
            """)
    List<Object[]> countUnreadByConversation(@Param("me") UUID me);
}
