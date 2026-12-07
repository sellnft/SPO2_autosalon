package org.example.backend.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RecycleFeeRequestDto(
        @NotNull @Min(500) @Max(10000)
        Integer engineVolumeCc,

        @NotNull @Min(1) @Max(1000)
        Integer powerHp,

        boolean vehicleOlderThanThreeYears,
        boolean personalUse
) {}
