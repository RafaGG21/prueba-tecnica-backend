package com.rafa.justmutuals.chat;

import com.rafa.justmutuals.shared.model.BaseEntity;
import com.rafa.justmutuals.user.UserProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Chat 1 a 1. userOne/userTwo se guardan ordenados para que la pareja sea unica. */
@Entity
@Table(name = "conversations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_one_id", "user_two_id"}))
public class Conversation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_one_id", nullable = false)
    private UserProfile userOne;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_two_id", nullable = false)
    private UserProfile userTwo;

    private Instant lastMessageAt;

    @Column(length = 200)
    private String lastMessagePreview;

    protected Conversation() {
    }

    public Conversation(UserProfile userOne, UserProfile userTwo) {
        this.userOne = userOne;
        this.userTwo = userTwo;
    }

    public boolean hasParticipant(UUID userId) {
        return userOne.getId().equals(userId) || userTwo.getId().equals(userId);
    }

    public UserProfile other(UUID userId) {
        return userOne.getId().equals(userId) ? userTwo : userOne;
    }

    public void registerMessage(ChatMessage message) {
        this.lastMessageAt = message.getCreatedAt();
        String c = message.getContent();
        this.lastMessagePreview = c.length() > 200 ? c.substring(0, 197) + "..." : c;
    }

    public UserProfile getUserOne() {
        return userOne;
    }

    public UserProfile getUserTwo() {
        return userTwo;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public String getLastMessagePreview() {
        return lastMessagePreview;
    }
}
