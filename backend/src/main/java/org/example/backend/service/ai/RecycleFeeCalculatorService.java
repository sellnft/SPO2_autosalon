package org.example.backend.service.ai;

import org.example.backend.dto.ai.RecycleFeeRequestDto;
import org.example.backend.dto.ai.RecycleFeeResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;

@Service
public class RecycleFeeCalculatorService {

    private static final int CALCULATION_YEAR = 2026;
    private static final int BASE_RATE_RUBLES = 20_000;

    // Диапазоны мощности: <=70, <=100, <=130, <=160, <=190, ... <=500, >500 л.с.
    private static final int[] POWER_LIMITS = {
            70, 100, 130, 160, 190, 220, 250, 280,
            310, 340, 370, 400, 430, 460, 500, Integer.MAX_VALUE
    };

    // Коэффициенты для стандартной ставки: [объёмный диапазон][диапазон мощности].
    // Первая строка — до 1000 см³, далее 1001–2000, 2001–3000,
    // 3001–3500 и свыше 3500 см³.
    private static final String[][] NEW_COEFFICIENTS = {
            {"14.88", "14.88", "14.88", "14.88", "15.36", "15.84", "16.20", "17.28", "17.28", "17.28", "17.28", "17.28", "17.28", "17.28", "17.28", "17.28"},
            {"40.04", "40.04", "40.04", "40.04", "45.00", "47.64", "50.52", "57.12", "64.56", "72.96", "83.16", "94.80", "108.00", "123.24", "140.40", "160.08"},
            {"112.52", "112.52", "112.52", "112.52", "115.34", "118.20", "120.12", "126.00", "131.04", "136.32", "141.72", "147.48", "153.36", "159.48", "165.84", "172.44"},
            {"129.20", "129.20", "129.20", "129.20", "131.76", "134.40", "137.16", "140.52", "144.00", "151.92", "160.32", "169.20", "178.44", "188.28", "198.60", "209.52"},
            {"164.53", "164.53", "164.53", "164.53", "167.28", "170.16", "173.04", "176.52", "180.00", "186.36", "192.88", "199.68", "206.64", "213.84", "221.28", "229.08"}
    };

    private static final String[][] OLD_COEFFICIENTS = {
            {"27.60", "27.60", "27.60", "27.60", "28.44", "29.28", "30.12", "30.12", "30.12", "30.12", "30.12", "30.12", "30.12", "30.12", "30.12", "30.12"},
            {"70.44", "70.44", "70.44", "70.44", "74.64", "79.20", "83.88", "91.92", "100.56", "110.16", "120.60", "132.00", "144.60", "158.40", "173.40", "189.84"},
            {"170.36", "170.36", "170.36", "170.36", "172.80", "175.08", "177.60", "183.00", "188.52", "193.68", "199.08", "204.72", "210.48", "216.36", "222.36", "228.60"},
            {"197.81", "197.81", "197.81", "197.81", "200.04", "202.20", "204.36", "207.24", "212.40", "217.80", "224.28", "231.00", "237.96", "245.04", "252.48", "260.04"},
            {"216.29", "216.29", "216.29", "216.29", "219.48", "222.84", "226.20", "231.36", "236.64", "249.60", "263.40", "277.92", "293.16", "309.36", "326.40", "344.28"}
    };

    public RecycleFeeResponseDto calculate(RecycleFeeRequestDto request) {
        if (Year.now().getValue() != CALCULATION_YEAR) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Таблица коэффициентов в этой версии рассчитана на 2026 год и требует обновления.");
        }

        int volume = request.engineVolumeCc();
        int power = request.powerHp();
        int volumeIndex = volume <= 1000 ? 0
                : volume <= 2000 ? 1
                : volume <= 3000 ? 2
                : volume <= 3500 ? 3 : 4;
        int powerIndex = 0;
        while (powerIndex < POWER_LIMITS.length - 1 && power > POWER_LIMITS[powerIndex]) {
            powerIndex++;
        }

        boolean preferential = request.personalUse() && volume <= 3000 && power <= 160;
        String coefficientText;
        if (preferential) {
            coefficientText = request.vehicleOlderThanThreeYears() ? "0.26" : "0.17";
        } else {
            String[][] matrix = request.vehicleOlderThanThreeYears() ? OLD_COEFFICIENTS : NEW_COEFFICIENTS;
            coefficientText = matrix[volumeIndex][powerIndex];
        }

        BigDecimal coefficient = new BigDecimal(coefficientText);
        BigDecimal amount = coefficient.multiply(BigDecimal.valueOf(BASE_RATE_RUBLES))
                .setScale(0, RoundingMode.HALF_UP);
        String vehicleCategory = switch (volumeIndex) {
            case 0 -> "до 1 000 см³";
            case 1 -> "1 001–2 000 см³";
            case 2 -> "2 001–3 000 см³";
            case 3 -> "3 001–3 500 см³";
            default -> "свыше 3 500 см³";
        };
        String powerCategory = powerIndex == POWER_LIMITS.length - 1
                ? "свыше 500 л.с."
                : (powerIndex == 0 ? "до 70 л.с." : (POWER_LIMITS[powerIndex - 1] + "–" + POWER_LIMITS[powerIndex] + " л.с."));

        String note = preferential
                ? "Льготный коэффициент рассчитан при подтверждении личного пользования. Перед уплатой проверьте все условия применения льготы и срок владения/отчуждения."
                : "Применён стандартный коэффициент. Итог зависит от корректности исходных характеристик и обстоятельств ввоза автомобиля.";
        note += " Расчёт по таблице коэффициентов на 2026 год; не является платёжным документом или официальным заключением таможенного органа.";

        return new RecycleFeeResponseDto(amount, coefficient, BASE_RATE_RUBLES,
                CALCULATION_YEAR, preferential, vehicleCategory, powerCategory, note);
    }
}
