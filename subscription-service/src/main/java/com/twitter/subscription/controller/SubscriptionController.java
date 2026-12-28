package com.twitter.subscription.controller;

import com.twitter.subscription.service.SubscriptionService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@RestController
public class SubscriptionController {

    private final SubscriptionService service;
    private final String internalApiKey;

    public SubscriptionController(
        SubscriptionService service,
        @Value("${services.internal-api-key}") String internalApiKey
    ) {
        this.service = service;
        this.internalApiKey = internalApiKey;
    }

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
            "message", "SubscriptionService is running"
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "OK");
    }

    @PostMapping("/subscriptions/{authorId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> subscribe(
        @PathVariable Long authorId,
        @AuthenticationPrincipal Long subscriberId
    ) {
        return service.subscribe(subscriberId, authorId);
    }

    @DeleteMapping("/subscriptions/{authorId}")
    public Map<String, Object> unsubscribe(
        @PathVariable Long authorId,
        @AuthenticationPrincipal Long subscriberId
    ) {
        return service.unsubscribe(subscriberId, authorId);
    }

    @GetMapping("/subscriptions/{authorId}/status")
    public Map<String, Object> status(
        @PathVariable Long authorId,
        @AuthenticationPrincipal Long subscriberId
    ) {
        return service.status(subscriberId, authorId);
    }

    @GetMapping("/subscriptions")
    public List<Map<String, Object>> getMySubscriptions(
        @AuthenticationPrincipal Long subscriberId
    ) {
        return service.getSubscriptions(subscriberId);
    }

    @GetMapping("/internal/users/{userId}/subscriptions/authors")
    public Map<String, Object> getAuthors(
        @PathVariable Long userId,
        @RequestHeader(
            value = "X-Internal-API-Key",
            required = false
        ) String apiKey
    ) {
        if (apiKey == null || !MessageDigest.isEqual(
            internalApiKey.getBytes(StandardCharsets.UTF_8),
            apiKey.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Forbidden"
            );
        }
return service.getAuthors(userId);
    }
}
