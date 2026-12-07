package org.example.backend.repository;

import org.example.backend.model.FavoriteAnnouncementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.Set;
import java.util.List;

@Repository
public interface FavoriteRepository extends JpaRepository<FavoriteAnnouncementEntity, Long> {
    Optional<FavoriteAnnouncementEntity> findByUserIdAndAnnouncementId(Long userId, Long announcementId);
    List<FavoriteAnnouncementEntity> findAllByUser_IdOrderByCreatedAtDesc(Long userId);
    long deleteAllByUser_Id(Long userId);

    @Query("select f.announcement.id from FavoriteAnnouncementEntity f where f.user.id = :userId")
    Set<Long> findAnnouncementIds(Long userId);
}
