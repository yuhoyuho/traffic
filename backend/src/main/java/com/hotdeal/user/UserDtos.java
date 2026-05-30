package com.hotdeal.user;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class UserDtos {
    private UserDtos() {
    }

    public record CreateUserRequest(
            @Email @NotBlank String email,
            @NotBlank String name
    ) {
    }

    public record UserResponse(
            Long id,
            String email,
            String name,
            Instant createdAt
    ) {
        public static UserResponse from(UserAccount user) {
            return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getCreatedAt());
        }
    }
}
