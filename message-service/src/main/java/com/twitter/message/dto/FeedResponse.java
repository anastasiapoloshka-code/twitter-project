package com.twitter.message.dto;

import java.util.List;

public record FeedResponse(
    Long user_id,
    List<MessageResponse> messages,
    Long next_before_id
) {}
