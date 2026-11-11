package com.rafa.justmutuals.chat;

import com.rafa.justmutuals.chat.ChatDtos.ConversationSummary;
import com.rafa.justmutuals.chat.ChatDtos.MessageResponse;
import com.rafa.justmutuals.shared.ApiExceptionHandler;
import com.rafa.justmutuals.user.UserProfile;
import com.rafa.justmutuals.user.UserService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChatService {

    private static final int PAGE = 100;

    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final UserService users;

    public ChatService(ConversationRepository conversations, ChatMessageRepository messages, UserService users) {
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
    }

    /** Devuelve el chat existente con ese usuario o crea uno nuevo. */
    @Transactional
    public ConversationSummary start(UUID meId, UUID otherId) {
        if (meId.equals(otherId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes abrir un chat contigo mismo");
        }
        UserProfile me = users.require(meId);
        UserProfile other = users.require(otherId);
        boolean meFirst = meId.compareTo(otherId) < 0;
        UserProfile one = meFirst ? me : other;
        UserProfile two = meFirst ? other : me;
        Conversation c = conversations.findPair(one.getId(), two.getId())
                .orElseGet(() -> conversations.save(new Conversation(one, two)));
        return summary(c, meId, 0);
    }

    @Transactional(readOnly = true)
    public List<ConversationSummary> list(UUID meId) {
        Map<UUID, Long> unread = new HashMap<>();
        for (Object[] row : messages.countUnreadByConversation(meId)) {
            unread.put((UUID) row[0], ((Number) row[1]).longValue());
        }
        return conversations.findAllFor(meId).stream()
                .map(c -> summary(c, meId, unread.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationSummary get(UUID meId, UUID conversationId) {
        return summary(requireParticipant(meId, conversationId), meId, 0);
    }

    /**
     * Sin afterId: ultimos 100 mensajes. Con afterId: los posteriores (para polling).
     * Marca como leidos los mensajes recibidos.
     */
    @Transactional
    public List<MessageResponse> messages(UUID meId, UUID conversationId, Long afterId) {
        requireParticipant(meId, conversationId);
        List<ChatMessage> list;
        if (afterId == null) {
            list = new ArrayList<>(messages.findLatest(conversationId, PageRequest.of(0, PAGE)));
            Collections.reverse(list);
        } else {
            list = messages.findAfter(conversationId, afterId, PageRequest.of(0, PAGE));
        }
        messages.markRead(conversationId, meId, Instant.now());
        return list.stream().map(m -> toResponse(m, meId)).toList();
    }

    @Transactional
    public MessageResponse send(UUID meId, UUID conversationId, String content) {
        Conversation c = requireParticipant(meId, conversationId);
        UserProfile me = c.getUserOne().getId().equals(meId) ? c.getUserOne() : c.getUserTwo();
        ChatMessage msg = messages.save(new ChatMessage(c, me, content.trim()));
        c.registerMessage(msg);
        return toResponse(msg, meId);
    }

    private Conversation requireParticipant(UUID meId, UUID conversationId) {
        return conversations.findWithUsers(conversationId)
                .filter(c -> c.hasParticipant(meId))
                .orElseThrow(() -> ApiExceptionHandler.notFound("Chat"));
    }

    private static ConversationSummary summary(Conversation c, UUID meId, long unread) {
        UserProfile other = c.other(meId);
        return new ConversationSummary(c.getId(), other.getId(), other.getDisplayName(),
                c.getLastMessagePreview(), c.getLastMessageAt(), unread);
    }

    private static MessageResponse toResponse(ChatMessage m, UUID meId) {
        UUID senderId = m.getSender().getId();
        return new MessageResponse(m.getId(), senderId, senderId.equals(meId), m.getContent(), m.getCreatedAt(),
                m.getReadAt() != null);
    }
}
