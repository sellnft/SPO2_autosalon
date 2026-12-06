package org.example.backend.security;

import org.example.backend.dto.TokenValidDto;
import org.example.backend.model.RefreshTokenEntity;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.RefreshTokenRepository;
import org.example.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               UserRepository userRepository,
                               JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public TokenValidDto login(UserEntity user) {
        String access = jwtService.generateAccess(user.getLogin());
        String refresh = jwtService.generateRefresh(user.getLogin());
        saveRefresh(user, refresh);
        return new TokenValidDto(access, refresh);
    }

    @Transactional
    public TokenValidDto rotate(String refreshToken) {
        if (!jwtService.isValid(refreshToken)) {
            throw new RuntimeException("invalid refresh token");
        }

        String hash = jwtService.hash(refreshToken);
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new RuntimeException("refresh not found"));

        if (stored.isUsed()) {
            refreshTokenRepository.deleteAllByUser_Id(stored.getUser().getId());
            throw new RuntimeException("refresh reused, all tokens revoked");
        }

        if (stored.getExpAt().isBefore(Instant.now())) {
            throw new RuntimeException("refresh expired");
        }

        stored.setUsed(true);
        refreshTokenRepository.save(stored);

        UserEntity user = stored.getUser();
        String newAccess = jwtService.generateAccess(user.getLogin());
        String newRefresh = jwtService.generateRefresh(user.getLogin());
        saveRefresh(user, newRefresh);

        return new TokenValidDto(newAccess, newRefresh);
    }

    private void saveRefresh(UserEntity user, String refreshToken) {
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setUser(user);
        entity.setTokenHash(jwtService.hash(refreshToken));
        entity.setExpAt(Instant.now().plusMillis(604800000L));
        entity.setUsed(false);
        refreshTokenRepository.save(entity);
    }
    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.deleteAllByUser_Id(userId);
    }
}
