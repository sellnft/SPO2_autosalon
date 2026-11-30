package org.example.backend.repository;

import org.example.backend.model.FavoriteAnnouncementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<FavoriteAnnouncementEntity, Long> {
    Optional<FavoriteAnnouncementEntity> findByUserIdAndAnnouncementId(Long userId, Long announcementId);
}
