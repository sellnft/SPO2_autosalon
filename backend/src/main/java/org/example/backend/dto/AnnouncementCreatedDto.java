package org.example.backend.dto;

import org.example.backend.model.AnnouncementEntity;

import java.time.LocalDateTime;

public record AnnouncementCreatedDto(Long id, LocalDateTime createdAt, Long authorId) {
    public static AnnouncementCreatedDto from(AnnouncementEntity announcement) {
        return new AnnouncementCreatedDto(announcement.getId(), announcement.getCreatedAt(), announcement.getUser().getId());
    }
}
