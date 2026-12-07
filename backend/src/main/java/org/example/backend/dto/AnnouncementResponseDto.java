package org.example.backend.dto;

import org.example.backend.enums.ConditionType;
import org.example.backend.enums.DriveWheelsType;
import org.example.backend.enums.TransimissionType;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.model.UserEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AnnouncementResponseDto(
        Long id,
        String authorLogin,
        String title,
        String brand,
        String model,
        String vin,
        Integer year,
        BigDecimal price,
        Integer mileage,
        String bodyType,
        DriveWheelsType driveWheels,
        TransimissionType transmissionType,
        Float engineVolume,
        Integer enginePower,
        String color,
        String description,
        String city,
        ConditionType carCondition,
        LocalDateTime createdAt,
        Long authorId,
        String authorName,
        String authorPhone,
        boolean isLiked,
        List<String> images
) {
    public static AnnouncementResponseDto from(AnnouncementEntity entity, List<String> images, boolean isLiked) {
        UserEntity user = entity.getUser();
        return new AnnouncementResponseDto(
                entity.getId(),
                user != null ? user.getLogin() : null,
                entity.getTitle(),
                entity.getBrand(),
                entity.getModel(),
                entity.getVin(),
                entity.getYear(),
                entity.getPrice(),
                entity.getMileage(),
                entity.getBodyType(),
                entity.getDriveWheels(),
                entity.getTransmissionType(),
                entity.getEngineVolume(),
                entity.getEnginePower(),
                entity.getColor(),
                entity.getDescription(),
                entity.getCity(),
                entity.getCarCondition(),
                entity.getCreatedAt(),
                user != null ? user.getId() : null,
                user != null ? user.getFirstName() : null,   // Поправь геттер, если поле называется иначе (например, getFirstName())
                user != null ? user.getPhone() : null,  // Поправь геттер, если поле называется иначе (например, getPhoneNumber())
                isLiked,
                images
        );
    }
}
