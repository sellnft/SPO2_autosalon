package org.example.backend.dto;

import org.example.backend.enums.StatusType;
import org.example.backend.enums.UserRole;
import org.example.backend.model.UserEntity;

import java.time.LocalDateTime;

public record UserMeResponse(
        Long id,
        String login,
        String email,
        String phone,
        String firstName,
        String lastName,
        String avatarUrl,
        UserRole role,
        StatusType status,
        Boolean isEmailVerified,
        Boolean twoFactorEnabled,
        Boolean isActive,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String city,
        String telegram,
        String whatsapp
) {
    public static UserMeResponse from(UserEntity user) {
        return new UserMeResponse(
                user.getId(),
                user.getLogin(),
                user.getEmail(),
                user.getPhone(),
                user.getFirstName(),
                user.getLastName(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getStatus(),
                user.getEmailVerified() != null,
                user.getTwoFactorEnabled(),
                user.getIsActive(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getCity(),
                user.getTelegram(),
                user.getWhatsapp()
        );
    }
}
