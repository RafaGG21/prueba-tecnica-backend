package com.rafa.justmutuals.chat;

import com.rafa.justmutuals.chat.ChatDtos.ConversationSummary;
import com.rafa.justmutuals.chat.ChatDtos.MessageResponse;
import com.rafa.justmutuals.chat.ChatDtos.SendMessageRequest;
import com.rafa.justmutuals.chat.ChatDtos.StartChatRequest;
import com.rafa.justmutuals.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chats;

    public ChatController(ChatService chats) {
        this.chats = chats;
    }

    @GetMapping
    public List<ConversationSummary> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return chats.list(me.id());
    }

    @PostMapping
    public ConversationSummary start(@AuthenticationPrincipal AuthenticatedUser me,
                                     @Valid @RequestBody StartChatRequest req) {
        return chats.start(me.id(), req.userId());
    }

    @GetMapping("/{id}")
    public ConversationSummary get(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        return chats.get(me.id(), id);
    }

    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                          @RequestParam(required = false) Long afterId) {
        return chats.messages(me.id(), id, afterId);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                @Valid @RequestBody SendMessageRequest req) {
        return chats.send(me.id(), id, req.content());
    }
}
