package com.twitter.subscription.repository;

import com.twitter.subscription.entity.Subscription;
import com.twitter.subscription.entity.SubscriptionId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubscriptionRepository
    extends JpaRepository<Subscription, SubscriptionId> {

    boolean existsBySubscriberIdAndAuthorId(
        Long subscriberId,
        Long authorId
    );

    List<Subscription> findBySubscriberIdOrderByCreatedAtDesc(
        Long subscriberId
    );

    List<Subscription> findBySubscriberIdOrderByCreatedAtDesc(
        Long subscriberId,
        org.springframework.data.domain.Pageable pageable
    );

    void deleteBySubscriberIdAndAuthorId(
        Long subscriberId,
        Long authorId
    );
}
