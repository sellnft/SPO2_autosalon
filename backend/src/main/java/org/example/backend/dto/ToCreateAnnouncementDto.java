package org.example.backend.dto;

import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

public record ToCreateAnnouncementDto(
        Long currentUserId,
        String title,
        String brand,
        String model,
        String vin,
        Integer year,
        BigDecimal price,
        Integer mileage,
        String bodyType,
        String driveWheelsType,
        String transmissionType,
        Float engineVolume,
        Integer enginePower,
        String color,
        String description,
        String city,
        String carCondition
        ) {
}
