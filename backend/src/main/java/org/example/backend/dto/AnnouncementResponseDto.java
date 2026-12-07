package org.example.backend.dto;

import org.example.backend.enums.ConditionType;
import org.example.backend.enums.DriveWheelsType;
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
        String transmissionType,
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
        List<String> images,
        Integer viewsCount,
        String engineType,
        String steeringWheel,
        Integer owners,
        String country,
        Boolean hasAccidents,
        Boolean serviceHistory,
        Boolean negotiable,
        String contactMethod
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
                transmissionCode(entity),
                entity.getEngineVolume(),
                entity.getEnginePower(),
                entity.getColor(),
                entity.getDescription(),
                entity.getCity(),
                entity.getCarCondition(),
                entity.getCreatedAt(),
                user != null ? user.getId() : null,
                user != null ? user.getFirstName() : null,
                user != null && !"chat".equals(entity.getContactMethod()) ? user.getPhone() : null,
                isLiked,
                images,
                entity.getViewsCount(),
                entity.getEngineType(),
                entity.getSteeringWheel(),
                entity.getOwners(),
                entity.getCountry(),
                entity.getHasAccidents(),
                entity.getServiceHistory(),
                entity.getNegotiable(),
                entity.getContactMethod()
        );
    }

    private static String transmissionCode(AnnouncementEntity entity) {
        if (entity.getTransmissionVariant() != null) return entity.getTransmissionVariant();
        return entity.getTransmissionType() == null ? null : entity.getTransmissionType().name();
    }
}
