package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.AnnouncementResponseDto;
import org.example.backend.dto.ToCreateAnnouncementDto;
import org.example.backend.enums.ConditionType;
import org.example.backend.enums.DriveWheelsType;
import org.example.backend.enums.TransimissionType;
import org.example.backend.exception.AnnouncementNotFoundException;
import org.example.backend.exception.VinAlreadyExistsException;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.AnnouncementRepository;
import org.example.backend.repository.FavoriteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AnnouncementService {
    private static final String PHOTOS_FOLDER = "announcements";

    private final AnnouncementRepository repository;
    private final FavoriteRepository favoriteRepository;

    @Transactional
    public AnnouncementResponseDto createAnnouncement(UserEntity user, ToCreateAnnouncementDto dto,
                                                       List<MultipartFile> files) {
        if (repository.existsByVin(dto.vin())) {
            throw new VinAlreadyExistsException("VIN уже существует в базе: " + dto.vin());
        }
        AnnouncementEntity entity = new AnnouncementEntity();
        entity.setUser(user);
        entity.setViewsCount(0);
        entity.setCreatedAt(LocalDateTime.now());
        applyFields(entity, dto);
        updatePhotos(entity, files, List.of());
        return AnnouncementResponseDto.from(repository.save(entity), readImages(entity), false);
    }

    @Transactional
    public AnnouncementResponseDto updateAnnouncement(Long id, UserEntity user, ToCreateAnnouncementDto dto,
                                                       List<MultipartFile> files, List<String> photoOrder) {
        AnnouncementEntity entity = findOwnedAnnouncement(id, user);
        if (repository.existsByVinAndIdNot(dto.vin(), id)) {
            throw new VinAlreadyExistsException("VIN уже существует в базе: " + dto.vin());
        }
        updatePhotos(entity, files, photoOrder);
        applyFields(entity, dto);
        return toResponse(entity, favoriteIds(user.getId()));
    }

    @Transactional
    public void deleteAnnouncement(Long id, UserEntity user) {
        AnnouncementEntity entity = findOwnedAnnouncement(id, user);
        entity.getImageUrls().forEach(url -> ImageStorage.deleteAfterCommit(PHOTOS_FOLDER, url));
        repository.delete(entity);
    }

    @Transactional
    public void incrementViews(Long id) {
        if (repository.incrementViews(id) == 0) throw notFound(id);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponseDto> getAllAnnouncements(Long currentUserId, Long sellerId) {
        Set<Long> likedIds = favoriteIds(currentUserId);
        List<AnnouncementEntity> entries = sellerId == null
                ? repository.findAll()
                : repository.findAllByUser_Id(sellerId);
        return entries.stream().map(entity -> toResponse(entity, likedIds)).toList();
    }

    @Transactional(readOnly = true)
    public AnnouncementResponseDto getAnnouncementById(Long id, Long currentUserId) {
        return toResponse(findAnnouncement(id), favoriteIds(currentUserId));
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponseDto> getFavouriteAnnouncements(Long userId) {
        return favoriteRepository.findAllByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(item -> item.getAnnouncement())
                .map(entity -> AnnouncementResponseDto.from(entity, readImages(entity), true))
                .toList();
    }

    private Set<Long> favoriteIds(Long userId) {
        return userId == null ? Set.of() : favoriteRepository.findAnnouncementIds(userId);
    }

    private AnnouncementResponseDto toResponse(AnnouncementEntity entity, Set<Long> likedIds) {
        return AnnouncementResponseDto.from(entity, readImages(entity), likedIds.contains(entity.getId()));
    }

    private AnnouncementEntity findAnnouncement(Long id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    private AnnouncementEntity findOwnedAnnouncement(Long id, UserEntity user) {
        AnnouncementEntity entity = repository.lockById(id).orElseThrow(() -> notFound(id));
        if (!user.getId().equals(entity.getUser().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Изменять объявление может только автор");
        }
        return entity;
    }

    private static AnnouncementNotFoundException notFound(Long id) {
        return new AnnouncementNotFoundException("Объявление не найдено: " + id);
    }

    private void applyFields(AnnouncementEntity entity, ToCreateAnnouncementDto dto) {
        entity.setTitle(dto.title());
        entity.setBrand(dto.brand());
        entity.setModel(dto.model());
        entity.setVin(dto.vin());
        entity.setYear(dto.year());
        entity.setPrice(dto.price());
        entity.setMileage(dto.mileage());
        entity.setBodyType(dto.bodyType());
        entity.setDriveWheels(DriveWheelsType.valueOf(dto.driveWheelsType()));
        switch (dto.transmissionType()) {
            case "ROBOTIC", "CVT" -> {
                entity.setTransmissionType(TransimissionType.AUTOMATIC);
                entity.setTransmissionVariant(dto.transmissionType());
            }
            default -> {
                entity.setTransmissionType(TransimissionType.valueOf(dto.transmissionType()));
                entity.setTransmissionVariant(null);
            }
        }
        entity.setEngineVolume(dto.engineVolume());
        entity.setEnginePower(dto.enginePower());
        entity.setColor(dto.color());
        entity.setDescription(dto.description());
        entity.setCity(dto.city());
        entity.setCarCondition(ConditionType.valueOf(dto.carCondition()));
        entity.setEngineType(dto.engineType());
        entity.setSteeringWheel(dto.steeringWheel());
        entity.setOwners(dto.owners());
        entity.setCountry(dto.country());
        entity.setHasAccidents(dto.hasAccidents());
        entity.setServiceHistory(dto.serviceHistory());
        entity.setNegotiable(dto.negotiable());
        entity.setContactMethod(dto.contactMethod());
        entity.setUpdatedAt(LocalDateTime.now());
    }

    private List<String> readImages(AnnouncementEntity entity) {
        if (Boolean.TRUE.equals(entity.getPhotosManaged()) || !entity.getImageUrls().isEmpty()) {
            return List.copyOf(entity.getImageUrls());
        }
        if (!entity.getLegacyImageUrls().isEmpty()) return List.copyOf(entity.getLegacyImageUrls());
        if (entity.getTitle() == null) return List.of();
        String safeTitle = entity.getTitle().replaceAll("[^a-zA-Zа-яА-Я0-9._-]", "_");
        String folder = entity.getUser().getId() + "_" + safeTitle;
        Path directory = Path.of("img", folder);
        if (!Files.isDirectory(directory)) return List.of();

        try (var stream = Files.list(directory)) {
            return stream.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(Path::getFileName))
                    .map(path -> "/img/" + folder + "/" + path.getFileName())
                    .toList();
        } catch (IOException ex) {
            return List.of();
        }
    }

    private void updatePhotos(AnnouncementEntity entity, List<MultipartFile> uploads, List<String> order) {
        List<MultipartFile> files = uploads == null ? List.of() : uploads;
        List<String> current = entity.getId() == null ? List.of() : readImages(entity);
        List<String> requested = order == null ? List.of() : order;
        long retained = order == null ? current.size() : requested.stream().filter(value -> !value.equals("new")).count();
        if (files.size() + retained > 20) {
            throw new IllegalArgumentException("Максимум 20 фотографий");
        }
        if ((!requested.isEmpty() && requested.stream().filter("new"::equals).count() != files.size())
                || requested.stream().anyMatch(value -> !value.equals("new") && !current.contains(value))) {
            throw new IllegalArgumentException("Некорректный список фотографий");
        }

        List<String> added = files.stream().map(file -> ImageStorage.save(PHOTOS_FOLDER, file)).toList();
        List<String> next = new ArrayList<>();
        if (requested.isEmpty()) {
            if (order == null) next.addAll(current);
            next.addAll(added);
        } else {
            var newPhotos = added.iterator();
            for (String photo : requested) next.add(photo.equals("new") ? newPhotos.next() : photo);
        }
        current.stream().filter(url -> !next.contains(url))
                .forEach(url -> ImageStorage.deleteAfterCommit(PHOTOS_FOLDER, url));
        entity.getImageUrls().clear();
        entity.getImageUrls().addAll(next);
        entity.setPhotosManaged(true);
    }
}
