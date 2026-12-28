package com.twitter.subscription.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "subscriptions")
@IdClass(SubscriptionId.class)
public class Subscription {

    @Id
    @Column(name = "subscriber_id")
    private Long subscriberId;

    @Id
    @Column(name = "author_id")
    private Long authorId;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    public Subscription() {
    }

    @PrePersist
    public void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    public Long getSubscriberId() {
        return subscriberId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setSubscriberId(Long subscriberId) {
        this.subscriberId = subscriberId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }
}
