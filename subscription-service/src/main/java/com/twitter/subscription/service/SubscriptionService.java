package com.twitter.subscription.service;

import com.twitter.subscription.entity.Subscription;
import com.twitter.subscription.repository.SubscriptionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class SubscriptionService {

    private final SubscriptionRepository repository;
    private final UserServiceClient userClient;

    public SubscriptionService(
        SubscriptionRepository repository,
        UserServiceClient userClient
    ) {
        this.repository = repository;
        this.userClient = userClient;
    }

    @Transactional
    public Map<String, Object> subscribe(Long subscriberId, Long authorId) {

        if (subscriberId.equals(authorId)) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "You cannot subscribe to yourself"
            );
        }

        Map<?, ?> subscriber = userClient.getUser(subscriberId);
        Map<?, ?> author = userClient.getUser(authorId);

        if (!"subscriber".equals(subscriber.get("role"))) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only subscribers can subscribe"
            );
        }

        if (!"producer".equals(author.get("role"))) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You can subscribe only to producers"
            );
        }

        if (repository.existsBySubscriberIdAndAuthorId(
            subscriberId, authorId
        )) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Subscription already exists"
            );
        }

        Subscription subscription = new Subscription();
        subscription.setSubscriberId(subscriberId);
        subscription.setAuthorId(authorId);

        Subscription saved = repository.save(subscription);

        return Map.of(
            "subscriber_id", saved.getSubscriberId(),
            "author_id", saved.getAuthorId(),
            "created_at", saved.getCreatedAt()
        );
    }

    @Transactional
    public Map<String, Object> unsubscribe(
        Long subscriberId,
        Long authorId
    ) {
        if (!repository.existsBySubscriberIdAndAuthorId(
            subscriberId, authorId
        )) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Subscription not found"
            );
        }

        repository.deleteBySubscriberIdAndAuthorId(
            subscriberId, authorId
        );

        return Map.of(
            "message", "Successfully unsubscribed",
            "subscriber_id", subscriberId,
            "author_id", authorId
        );
    }

    public Map<String, Object> status(
        Long subscriberId,
        Long authorId
    ) {
        return Map.of(
            "subscriber_id", subscriberId,
            "author_id", authorId,
            "subscribed",
            repository.existsBySubscriberIdAndAuthorId(
                subscriberId, authorId
            )
        );
    }

    public List<Map<String, Object>> getSubscriptions(
        Long subscriberId
    ) {
        return repository
            .findBySubscriberIdOrderByCreatedAtDesc(subscriberId)
            .stream()
            .map(item -> Map.<String, Object>of(
                "author_id", item.getAuthorId(),
                "created_at", item.getCreatedAt()
            ))
            .toList();
    }

    public Map<String, Object> getAuthors(Long subscriberId) {
List<Long> authorIds = repository
            .findBySubscriberIdOrderByCreatedAtDesc(subscriberId)
            .stream()
            .map(Subscription::getAuthorId)
            .toList();

        return Map.of(
            "user_id", subscriberId,
            "author_ids", authorIds
        );
    }
}
