package org.example.backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.AnnouncementResponseDto;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.dto.ToCreateAnnouncementDto;
import org.example.backend.dto.ToLikeAnnouncementDto;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.UserRepository;
import org.example.backend.service.AnnouncementService;
import org.example.backend.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {
    private final AnnouncementService announcementService;
    private final FavoriteService favoriteService;
    private final UserRepository userRepository;

    @PostMapping("/create")
    public ResponseEntity<AnnouncementResponseDto> createNewAnnouncement(
            Authentication authentication,
            @Valid @ModelAttribute ToCreateAnnouncementDto dto,
            @RequestParam(required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(announcementService.createAnnouncement(currentUser(authentication), dto, files));
    }

    @PutMapping("/{id}")
    public AnnouncementResponseDto updateAnnouncement(
            Authentication authentication, @PathVariable Long id,
            @Valid @ModelAttribute ToCreateAnnouncementDto dto,
            @RequestParam(required = false) List<MultipartFile> files,
            @RequestParam(required = false) List<String> photoOrder) {
        return announcementService.updateAnnouncement(id, currentUser(authentication), dto, files, photoOrder);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(Authentication authentication, @PathVariable Long id) {
        announcementService.deleteAnnouncement(id, currentUser(authentication));
    }

    @PostMapping("/{id}/views")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void incrementViews(@PathVariable Long id) {
        announcementService.incrementViews(id);
    }

    @PostMapping("/like")
    public LikedAnnouncementDto likeAnnouncement(Authentication authentication, @RequestBody ToLikeAnnouncementDto dto) {
        return favoriteService.setFavourite(currentUser(authentication).getId(), dto.announcementId(), null);
    }

    @GetMapping("/all")
    public List<AnnouncementResponseDto> getAllAnnouncements(
            Authentication authentication, @RequestParam(required = false) Long sellerId) {
        return announcementService.getAllAnnouncements(userId(authentication), sellerId);
    }

    @GetMapping("/get/{id}")
    public AnnouncementResponseDto getAnnouncementById(Authentication authentication, @PathVariable Long id) {
        return announcementService.getAnnouncementById(id, userId(authentication));
    }

    private Long userId(Authentication authentication) {
        return authentication == null ? null : currentUser(authentication).getId();
    }

    private UserEntity currentUser(Authentication authentication) {
        return userRepository.findByLogin(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
