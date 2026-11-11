package com.rafa.justmutuals.chat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    @Query("select c from Conversation c where c.userOne.id = :one and c.userTwo.id = :two")
    Optional<Conversation> findPair(@Param("one") UUID userOne, @Param("two") UUID userTwo);

    @Query("""
            select c from Conversation c join fetch c.userOne join fetch c.userTwo
            where c.userOne.id = :userId or c.userTwo.id = :userId
            order by coalesce(c.lastMessageAt, c.createdAt) desc
            """)
    List<Conversation> findAllFor(@Param("userId") UUID userId);

    @Query("select c from Conversation c join fetch c.userOne join fetch c.userTwo where c.id = :id")
    Optional<Conversation> findWithUsers(@Param("id") UUID id);
}
