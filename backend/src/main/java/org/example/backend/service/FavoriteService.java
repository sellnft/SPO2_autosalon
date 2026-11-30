package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.model.AnnouncementEntity;
import org.example.backend.model.FavoriteAnnouncementEntity;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.AnnouncementRepository;
import org.example.backend.repository.FavoriteRepository;
import org.example.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    @Transactional
    public LikedAnnouncementDto likeAnnouncement(Long userId, Long announcementId) {
        Optional<FavoriteAnnouncementEntity> favouriteAnnouncement = favoriteRepository.findByUserIdAndAnnouncementId(userId, announcementId);

        if (favouriteAnnouncement.isPresent()) {
            favoriteRepository.delete(favouriteAnnouncement.get());
            return new LikedAnnouncementDto(announcementId, false);
        }

        UserEntity user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        AnnouncementEntity announcement = announcementRepository.findById(announcementId).orElseThrow(() -> new IllegalArgumentException("Announcement not found: " + announcementId));
        LocalDateTime nowTime = LocalDateTime.now();

        FavoriteAnnouncementEntity favorite = new FavoriteAnnouncementEntity();

        favorite.setUser(user);
        favorite.setAnnouncement(announcement);
        favorite.setCreatedAt(nowTime);

        favoriteRepository.save(favorite);
        return new LikedAnnouncementDto(announcementId, true);
    }
}
