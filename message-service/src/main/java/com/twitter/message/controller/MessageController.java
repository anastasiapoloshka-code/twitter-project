package com.twitter.message.controller;

import com.twitter.message.dto.MessageCreate;
import com.twitter.message.dto.MessageUpdate;
import com.twitter.message.dto.MessageResponse;
import com.twitter.message.dto.FeedResponse;
import com.twitter.message.service.MessageService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of("message", "MessageService is running");
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "OK");
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse create(
        @Valid @RequestBody MessageCreate request,
        @AuthenticationPrincipal Long userId
    ) {
        return messageService.create(request, userId);
    }

    @GetMapping("/messages/{messageId}")
    public MessageResponse getMessage(
        @PathVariable Long messageId
    ) {
        return messageService.getMessage(messageId);
    }

    @PatchMapping("/messages/{messageId}")
    public MessageResponse update(
        @PathVariable Long messageId,
        @Valid @RequestBody MessageUpdate request,
        @AuthenticationPrincipal Long userId
    ) {
        return messageService.update(messageId, request, userId);
    }

    @DeleteMapping("/messages/{messageId}")
    public Map<String, Object> delete(
        @PathVariable Long messageId,
        @AuthenticationPrincipal Long userId
    ) {
        messageService.delete(messageId, userId);

        return Map.of(
            "message", "Message deleted",
            "message_id", messageId
        );
    }

    @GetMapping("/feed")
    public FeedResponse feed(
        @RequestParam(defaultValue = "20") int limit,
        @RequestParam(required = false) Long before_id,
        @AuthenticationPrincipal Long userId
    ) {
        return messageService.getFeed(userId, limit, before_id);
    }
}
