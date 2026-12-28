package com.twitter.subscription.entity;

import java.io.Serializable;
import java.util.Objects;

public class SubscriptionId implements Serializable {

    private Long subscriberId;
    private Long authorId;

    public SubscriptionId() {
    }

    public SubscriptionId(Long subscriberId, Long authorId) {
        this.subscriberId = subscriberId;
        this.authorId = authorId;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof SubscriptionId other)) return false;

        return Objects.equals(subscriberId, other.subscriberId)
            && Objects.equals(authorId, other.authorId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subscriberId, authorId);
    }
}
