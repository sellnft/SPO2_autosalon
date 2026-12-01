package org.example.backend.controller;

import org.example.backend.dto.AnnouncementResponseDto;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.dto.ToLikeAnnouncementDto;
import org.example.backend.dto.LikedAnnouncementDto;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.AnnouncementCreatedDto;
import org.example.backend.dto.ToCreateAnnouncementDto;
import org.example.backend.service.AnnouncementService;
import org.example.backend.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final FavoriteService favoriteService;

    @PostMapping(value = "/create")
    public ResponseEntity<AnnouncementCreatedDto> createNewAnnouncement(@ModelAttribute ToCreateAnnouncementDto dto, @RequestParam(value = "files", required = false) MultipartFile[] files) {
        Long currentUserId = 2L; //TODO: сменить на реальное определение ID

        AnnouncementCreatedDto response = announcementService.createAnnouncement(
                currentUserId,
                dto.title(),
                dto.brand(),
                dto.model(),
                dto.vin(),
                dto.year(),
                dto.price(),
                dto.mileage(),
                dto.bodyType(),
                dto.driveWheelsType(),
                dto.transmissionType(),
                dto.engineVolume(),
                dto.enginePower(),
                dto.color(),
                dto.description(),
                dto.city(),
                dto.carCondition(),
                files
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/like")
    public ResponseEntity<LikedAnnouncementDto> likeAnnouncement(@RequestBody ToLikeAnnouncementDto dto) {
        LikedAnnouncementDto response = favoriteService.likeAnnouncement(dto.userId(), dto.announcementId());

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/all")
    public ResponseEntity<List<AnnouncementResponseDto>> getAllAnnouncements(
            @RequestParam(value = "userId", required = false) Long userId
    ) {
        return ResponseEntity.ok(announcementService.getAllAnnouncements(userId));
    }


    @GetMapping("/get/{id}")
    public ResponseEntity<AnnouncementResponseDto> getAnnouncementById(
            @PathVariable Long id,
            @RequestParam(value = "userId", required = false) Long userId
    ) {
        return ResponseEntity.ok(announcementService.getAnnouncementById(id, userId));
    }

}
