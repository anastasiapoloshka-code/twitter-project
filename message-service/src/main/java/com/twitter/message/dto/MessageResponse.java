package com.twitter.message.dto;

import com.twitter.message.entity.Message;
import java.time.OffsetDateTime;

public record MessageResponse(
    Long id,
    String text,
    Long author_id,
    OffsetDateTime created_at,
    OffsetDateTime updated_at
) {
    public static MessageResponse from(Message message) {
        return new MessageResponse(
            message.getId(),
            message.getText(),
            message.getAuthorId(),
            message.getCreatedAt(),
            message.getUpdatedAt()
        );
    }
}
