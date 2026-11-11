package com.rafa.justmutuals.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record StartChatRequest(@NotNull UUID userId) {
    }

    public record SendMessageRequest(@NotBlank @Size(max = 2000) String content) {
    }

    public record ConversationSummary(UUID id, UUID otherUserId, String otherUserName,
                                      String lastMessage, Instant lastMessageAt, long unread) {
    }

    public record MessageResponse(long id, UUID senderId, boolean mine, String content, Instant createdAt,
                                  boolean read) {
    }
}
