package org.example.backend.dto.ai;

import java.math.BigDecimal;

public record RecycleFeeResponseDto(
        BigDecimal amountRubles,
        BigDecimal coefficient,
        int baseRateRubles,
        int calculationYear,
        boolean preferentialRateApplied,
        String vehicleCategory,
        String powerCategory,
        String note
) {}
