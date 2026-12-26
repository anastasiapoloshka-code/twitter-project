CREATE TABLE subscriptions (
    subscriber_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW(),

    PRIMARY KEY (subscriber_id, author_id),

    CHECK (subscriber_id <> author_id)
);

CREATE INDEX idx_subscriptions_author
ON subscriptions (author_id);