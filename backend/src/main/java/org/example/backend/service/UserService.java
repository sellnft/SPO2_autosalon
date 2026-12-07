package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.TokenValidDto;
import org.example.backend.dto.UserMeResponse;
import org.example.backend.dto.UserRequestRegisterDto;
import org.example.backend.dto.UserResponseLoginDto;
import org.example.backend.dto.UserResponseRegisterDto;
import org.example.backend.enums.StatusType;
import org.example.backend.enums.UserRole;
import org.example.backend.exception.UserAlreadyExistsException;
import org.example.backend.exception.UserNotFoundException;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.UserRepository;
import org.example.backend.security.JwtService;
import org.example.backend.security.RefreshTokenService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public void validateBeforeAdd(String login, String email) {
        if (userRepository.existsByLogin(login)) {
            throw UserAlreadyExistsException.byLogin();
        }
        if (userRepository.existsByEmail(email)) {
            throw UserAlreadyExistsException.byEmail(email);
        }
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        UserEntity userEntity = userRepository.findByLogin(login)
                .orElseThrow(() -> new UserNotFoundException("Пользователь не существует."));
        return User.builder()
                .username(userEntity.getLogin())
                .password(userEntity.getPasswordHash())
                .roles(userEntity.getRole().name())
                .disabled(!Boolean.TRUE.equals(userEntity.getIsActive())) // <-- Добавьте это
                .build();
    }


    @Transactional
    public UserResponseRegisterDto registerNewUser(UserRequestRegisterDto dto) {
        validateBeforeAdd(dto.login(), dto.email());

        UserEntity user = new UserEntity();
        user.setLogin(dto.login());
        user.setEmail(dto.email());
        user.setPhone(dto.phone());
        user.setFirstName(dto.firstName());
        user.setLastName(dto.lastName());

        user.setPasswordHash(passwordEncoder.encode(dto.password()));

        user.setRole(UserRole.BASIC_USER);
        user.setStatus(StatusType.ONLINE);
        user.setTwoFactorEnabled(false);
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        UserEntity savedUser = userRepository.save(user);
        return UserResponseRegisterDto.from(savedUser);
    }

    public UserResponseLoginDto loginUser(String login, String password) {
        UserEntity user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UserNotFoundException("Неверный логин или пароль"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new UserNotFoundException("Неверный логин или пароль");
        }

        TokenValidDto tokens = refreshTokenService.login(user);

        return new UserResponseLoginDto(tokens.access(), tokens.refresh());
    }

    @Transactional
    public UserMeResponse updateAvatar(String login, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл аватара не может быть пустым");
        }

        UserEntity user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UserNotFoundException("Пользователь не найден: " + login));

        saveAvatar(login, file);

        // Сразу сохраняем актуальный путь в сущность для UserMeResponse
        user.setAvatarUrl(getUserAvatar(login));
        user.setUpdatedAt(LocalDateTime.now());

        return UserMeResponse.from(userRepository.save(user));
    }

    private void saveAvatar(String login, MultipartFile file) {
        String safeLogin = login.replaceAll("[^a-zA-Zа-яА-Я0-9._-]", "_");
        Path uploadDir = Paths.get("img", safeLogin);

        try {
            Files.createDirectories(uploadDir);

            // Очищаем папку от старого аватара (на случай если раньше был .png, а теперь загружают .jpg)
            try (var stream = Files.list(uploadDir)) {
                stream.filter(Files::isRegularFile).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }

            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            String newFileName = "avatar" + extension;
            Path filePath = uploadDir.resolve(newFileName);

            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка при сохранении аватара пользователя", e);
        }
    }

    public String getUserAvatar(String login) {
        String safeLogin = login.replaceAll("[^a-zA-Zа-яА-Я0-9._-]", "_");
        Path dirPath = Paths.get("img", safeLogin);

        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            return null;
        }

        try (var stream = Files.list(dirPath)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> "/img/" + safeLogin + "/" + path.getFileName().toString())
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }
}
