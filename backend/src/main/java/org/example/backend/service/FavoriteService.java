package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.exception.AnnouncementNotFoundException;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.model.FavoriteAnnouncementEntity;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.AnnouncementRepository;
import org.example.backend.repository.FavoriteRepository;
import org.example.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    @Transactional
    public LikedAnnouncementDto setFavourite(Long userId, Long announcementId, Boolean desired) {
        if (announcementId == null || announcementId <= 0) {
            throw new IllegalArgumentException("Некорректный ID объявления");
        }
        UserEntity user = userRepository.lockById(userId).orElseThrow();
        Optional<FavoriteAnnouncementEntity> favouriteAnnouncement = favoriteRepository.findByUserIdAndAnnouncementId(userId, announcementId);
        boolean liked = desired == null ? favouriteAnnouncement.isEmpty() : desired;

        if (!liked) {
            favouriteAnnouncement.ifPresent(favoriteRepository::delete);
            return new LikedAnnouncementDto(announcementId, false);
        }
        if (favouriteAnnouncement.isPresent()) return new LikedAnnouncementDto(announcementId, true);

        AnnouncementEntity announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException("Объявление не найдено: " + announcementId));
        LocalDateTime nowTime = LocalDateTime.now();

        FavoriteAnnouncementEntity favorite = new FavoriteAnnouncementEntity();

        favorite.setUser(user);
        favorite.setAnnouncement(announcement);
        favorite.setCreatedAt(nowTime);

        favoriteRepository.save(favorite);
        return new LikedAnnouncementDto(announcementId, true);
    }

    @Transactional
    public List<FavouriteItem> list(Long userId) {
        return favoriteRepository.findAllByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(item -> new FavouriteItem(item.getId(), item.getAnnouncement().getId(), item.getCreatedAt()))
                .toList();
    }

    public Set<Long> ids(Long userId) {
        return favoriteRepository.findAnnouncementIds(userId);
    }

    @Transactional
    public long clear(Long userId) {
        userRepository.lockById(userId).orElseThrow();
        return favoriteRepository.deleteAllByUser_Id(userId);
    }

    public record FavouriteItem(Long id, Long announcementId, LocalDateTime createdAt) {}
}
