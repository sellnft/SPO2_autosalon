package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.AnnouncementCreatedDto;
import org.example.backend.dto.AnnouncementResponseDto;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.enums.ConditionType;
import org.example.backend.enums.DriveWheelsType;
import org.example.backend.enums.TransimissionType;
import org.example.backend.exception.VinAlreadyExistsException;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.model.FavoriteAnnouncementEntity;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.AnnouncementRepository;
import org.example.backend.repository.FavoriteRepository;
import org.example.backend.repository.UserRepository;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.util.List;


@Service
@RequiredArgsConstructor
public class AnnouncementService {
    private final AnnouncementRepository repository;
    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;

    @Transactional
    public AnnouncementCreatedDto createAnnouncement(Long currentUserId, String title, String brand, String model, String vin, Integer year, BigDecimal price, Integer mileage, String bodyType, String driveWheelsType, String transmissionType, Float engineVolume, Integer enginePower, String color, String description, String city, String condition, MultipartFile[] files) {
        if(repository.existsByVin(vin)) {
            throw new VinAlreadyExistsException("VIN уже существует в базе: " + vin);
        }

        AnnouncementEntity newAnnouncement = new AnnouncementEntity();
        LocalDateTime nowTime = LocalDateTime.now();
        UserEntity user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found: " + currentUserId));



        newAnnouncement.setTitle(title);
        newAnnouncement.setBrand(brand);
        newAnnouncement.setModel(model);
        newAnnouncement.setVin(vin);
        newAnnouncement.setYear(year);
        newAnnouncement.setPrice(price);
        newAnnouncement.setMileage(mileage);
        newAnnouncement.setBodyType(bodyType);
        newAnnouncement.setDriveWheels(DriveWheelsType.valueOf(driveWheelsType));
        newAnnouncement.setTransmissionType(TransimissionType.valueOf(transmissionType));
        newAnnouncement.setEngineVolume(engineVolume);
        newAnnouncement.setEnginePower(enginePower);
        newAnnouncement.setDescription(description);
        newAnnouncement.setColor(color);
        newAnnouncement.setCity(city);
        newAnnouncement.setCarCondition(ConditionType.valueOf(condition));
        newAnnouncement.setCreatedAt(nowTime);
        newAnnouncement.setUser(user);
        AnnouncementEntity saved = repository.save(newAnnouncement);

        saveImages(currentUserId, title, files);

        return AnnouncementCreatedDto.from(saved);
    }

    private void saveImages(Long userId, String title, MultipartFile[] files) {
        if (files == null || files.length == 0) {
            return;
        }

        // Очищаем title от спецсимволов (слэши, двоеточия и т.д.), чтобы ОС разрешила создать папку
        String safeTitle = title.replaceAll("[^a-zA-Zа-яА-Я0-9._-]", "_");
        String folderName = userId + "_" + safeTitle;

        // Путь относительно корня проекта: ./img/{userId}_{title}
        Path uploadDir = Paths.get("img", folderName);

        try {
            Files.createDirectories(uploadDir);

            int counter = 1;
            for (MultipartFile file : files) {
                if (file.isEmpty()) {
                    continue;
                }

                // Вытаскиваем расширение оригинального файла (.jpg, .png и т.д.)
                String originalFilename = file.getOriginalFilename();
                String extension = "";
                if (originalFilename != null && originalFilename.contains(".")) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }

                String newFileName = "img_" + counter + extension;
                Path filePath = uploadDir.resolve(newFileName);

                Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
                counter++;
            }
        } catch (IOException e) {
            throw new RuntimeException("Ошибка при сохранении фотографий объявления", e);
        }
    }

    public List<String> getAnnouncementImages(Long userId, String title) {
        String safeTitle = title.replaceAll("[^a-zA-Zа-яА-Я0-9._-]", "_");
        String folderName = userId + "_" + safeTitle;
        Path dirPath = Paths.get("img", folderName);

        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            return List.of();
        }

        try (var stream = Files.list(dirPath)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> "/img/" + folderName + "/" + path.getFileName().toString())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public List<AnnouncementResponseDto> getAllAnnouncements(Long currentUserId) {
        return repository.findAll().stream()
                .map(entity -> {
                    List<String> images = getAnnouncementImages(entity.getUser().getId(), entity.getTitle());
                    boolean isLiked = currentUserId != null &&
                            favoriteRepository.findByUserIdAndAnnouncementId(currentUserId, entity.getId()).isPresent();
                    return AnnouncementResponseDto.from(entity, images, isLiked);
                })
                .toList();
    }

    public AnnouncementResponseDto getAnnouncementById(Long id, Long currentUserId) {
        AnnouncementEntity entity = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Объявление не найдено: " + id));
        List<String> images = getAnnouncementImages(entity.getUser().getId(), entity.getTitle());
        boolean isLiked = currentUserId != null &&
                favoriteRepository.findByUserIdAndAnnouncementId(currentUserId, id).isPresent();
        return AnnouncementResponseDto.from(entity, images, isLiked);
    }

}
