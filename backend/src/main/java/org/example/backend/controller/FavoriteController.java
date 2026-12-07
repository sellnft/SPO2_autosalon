package org.example.backend.controller;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.AnnouncementResponseDto;
import org.example.backend.dto.LikedAnnouncementDto;
import org.example.backend.repository.UserRepository;
import org.example.backend.service.FavoriteService;
import org.example.backend.service.AnnouncementService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/favourites")
@RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService favoriteService;
    private final AnnouncementService announcementService;
    private final UserRepository userRepository;

    @GetMapping
    public List<FavoriteService.FavouriteItem> list(Authentication authentication) {
        return favoriteService.list(userId(authentication));
    }

    @GetMapping("/announcements")
    public List<AnnouncementResponseDto> announcements(Authentication authentication) {
        return announcementService.getFavouriteAnnouncements(userId(authentication));
    }

    @PostMapping
    public LikedAnnouncementDto add(Authentication authentication, @RequestBody FavouriteRequest request) {
        return favoriteService.setFavourite(userId(authentication), request.announcementId(), true);
    }

    @DeleteMapping("/{id}")
    public LikedAnnouncementDto remove(Authentication authentication, @PathVariable Long id) {
        return favoriteService.setFavourite(userId(authentication), id, false);
    }

    @GetMapping("/{id}/exists")
    public Map<String, Boolean> exists(Authentication authentication, @PathVariable Long id) {
        return Map.of("isFavourite", ids(authentication).contains(id));
    }

    @GetMapping("/count")
    public Map<String, Integer> count(Authentication authentication) {
        return Map.of("count", ids(authentication).size());
    }

    @GetMapping("/ids")
    public Set<Long> ids(Authentication authentication) {
        return favoriteService.ids(userId(authentication));
    }

    @DeleteMapping
    public Map<String, Object> clear(Authentication authentication) {
        return Map.of("ok", true, "removed", favoriteService.clear(userId(authentication)));
    }

    private Long userId(Authentication authentication) {
        return userRepository.findByLogin(authentication.getName()).orElseThrow().getId();
    }

    public record FavouriteRequest(Long announcementId) {}
}
