package org.example.backend.repository;

import jakarta.persistence.LockModeType;
import org.example.backend.model.AnnouncementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnnouncementRepository extends JpaRepository<AnnouncementEntity, Long> {
    boolean existsByVin(String vin);
    boolean existsByVinAndIdNot(String vin, Long id);
    List<AnnouncementEntity> findAllByUser_Id(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AnnouncementEntity a where a.id = :id")
    Optional<AnnouncementEntity> lockById(Long id);

    @Modifying
    @Query("update AnnouncementEntity a set a.viewsCount = coalesce(a.viewsCount, 0) + 1 where a.id = :id")
    int incrementViews(Long id);
}
