package org.example.backend.service.ai;

import lombok.RequiredArgsConstructor;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.repository.AnnouncementRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiCatalogService {

    private final AnnouncementRepository announcementRepository;

    /**
     * Возвращает только публичные характеристики объявлений.
     * VIN, телефоны, логины, ID пользователей, свободные описания и заголовки
     * объявлений намеренно не передаются внешней языковой модели.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getLatestPublicListings() {
        List<AnnouncementEntity> announcements = announcementRepository.findAll(
                PageRequest.of(0, 25, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent();

        List<Map<String, Object>> result = new ArrayList<>();
        for (AnnouncementEntity item : announcements) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("brand", item.getBrand());
            row.put("model", item.getModel());
            row.put("year", item.getYear());
            row.put("priceRub", item.getPrice());
            row.put("mileageKm", item.getMileage());
            row.put("bodyType", item.getBodyType());
            row.put("transmission", item.getTransmissionVariant() != null
                    ? item.getTransmissionVariant() : item.getTransmissionType());
            row.put("engineVolumeLitres", item.getEngineVolume());
            row.put("enginePowerHp", item.getEnginePower());
            row.put("fuel", item.getEngineType());
            row.put("drive", item.getDriveWheels());
            row.put("city", item.getCity());
            row.put("condition", item.getCarCondition());
            row.put("hasAccidents", item.getHasAccidents());
            row.put("hasServiceHistory", item.getServiceHistory());
            result.add(row);
        }
        return result;
    }

}
