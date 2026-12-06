package org.example.backend.dto;

import org.example.backend.model.UserEntity;
import org.example.backend.enums.UserRole;

public record UserResponseRegisterDto(
        Long id,
        String login,
        String firstName,
        String email,
        UserRole role) {
    public static UserResponseRegisterDto from(UserEntity userEntity) {
        return new UserResponseRegisterDto(
                userEntity.getId(),
                userEntity.getLogin(),
                userEntity.getFirstName(),
                userEntity.getEmail(),
                userEntity.getRole());
    }
}
