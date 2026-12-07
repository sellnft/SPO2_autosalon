package org.example.backend.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record ToCreateAnnouncementDto(
        Long currentUserId,
        @NotBlank String title,
        String brand,
        String model,
        String vin,
        Integer year,
        BigDecimal price,
        Integer mileage,
        String bodyType,
        @NotBlank String driveWheelsType,
        @NotBlank String transmissionType,
        Float engineVolume,
        Integer enginePower,
        String color,
        String description,
        String city,
        @NotBlank String carCondition,
        String engineType,
        String steeringWheel,
        Integer owners,
        String country,
        Boolean hasAccidents,
        Boolean serviceHistory,
        Boolean negotiable,
        String contactMethod
        ) {
}
