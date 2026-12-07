package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.TokenValidDto;
import org.example.backend.dto.UserMeResponse;
import org.example.backend.dto.UserProfileUpdateDto;
import org.example.backend.dto.UserRequestRegisterDto;
import org.example.backend.dto.UserResponseLoginDto;
import org.example.backend.dto.UserResponseRegisterDto;
import org.example.backend.enums.StatusType;
import org.example.backend.enums.UserRole;
import org.example.backend.exception.UserAlreadyExistsException;
import org.example.backend.exception.UserNotFoundException;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.UserRepository;
import org.example.backend.security.RefreshTokenService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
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
        if (login == null || password == null) {
            throw invalidCredentials();
        }
        UserEntity user = userRepository.findByLogin(login)
                .or(() -> userRepository.findByEmail(login))
                .orElseThrow(UserService::invalidCredentials);

        if (!Boolean.TRUE.equals(user.getIsActive()) || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }

        TokenValidDto tokens = refreshTokenService.login(user);

        return new UserResponseLoginDto(tokens.access(), tokens.refresh());
    }

    private static ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль");
    }

    @Transactional
    public UserMeResponse updateProfile(String login, UserProfileUpdateDto dto) {
        UserEntity user = findUser(login);
        if (dto.email() != null && !dto.email().equals(user.getEmail())) {
            if (userRepository.existsByEmail(dto.email())) throw UserAlreadyExistsException.byEmail(dto.email());
            user.setEmail(dto.email());
            user.setEmailVerified(null);
        }
        if (dto.firstName() != null) user.setFirstName(dto.firstName());
        if (dto.lastName() != null) user.setLastName(dto.lastName());
        if (dto.phone() != null) user.setPhone(dto.phone().isEmpty() ? null : dto.phone());
        if (dto.city() != null) user.setCity(dto.city());
        if (dto.telegram() != null) user.setTelegram(dto.telegram());
        if (dto.whatsapp() != null) user.setWhatsapp(dto.whatsapp());
        user.setUpdatedAt(LocalDateTime.now());
        return UserMeResponse.from(user);
    }

    @Transactional
    public void deleteAvatar(String login) {
        UserEntity user = findUser(login);
        ImageStorage.deleteAfterCommit("avatars/" + user.getId(), user.getAvatarUrl());
        user.setAvatarUrl(null);
        user.setUpdatedAt(LocalDateTime.now());
    }

    private UserEntity findUser(String login) {
        return userRepository.lockByLogin(login)
                .orElseThrow(() -> new UserNotFoundException("Пользователь не найден"));
    }

    @Transactional
    public UserMeResponse updateAvatar(String login, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл аватара не может быть пустым");
        }

        UserEntity user = findUser(login);

        String folder = "avatars/" + user.getId();
        String previousAvatar = user.getAvatarUrl();
        user.setAvatarUrl(ImageStorage.save(folder, file));
        ImageStorage.deleteAfterCommit(folder, previousAvatar);
        user.setUpdatedAt(LocalDateTime.now());

        return UserMeResponse.from(user);
    }
}
