package com.ticketly.ticketly.user.response;

import com.ticketly.ticketly.user.User;
import java.time.Instant;

public record UserResponse(
    Long id, String name, String email, String avatarUrl, Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(), user.getName(), user.getEmail(), user.getAvatarUrl(), user.getCreatedAt()
        );
    }
}
