package com.twitter.user.dto;

import com.twitter.user.entity.User;
import java.time.OffsetDateTime;

public record UserResponse(
    Long id,
    String firstname,
    String lastname,
    String email,
    String phone_number,
    String role,
    OffsetDateTime created_at
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getFirstname(),
            user.getLastname(),
            user.getEmail(),
            user.getPhoneNumber(),
            user.getRole(),
            user.getCreatedAt()
        );
    }
}
