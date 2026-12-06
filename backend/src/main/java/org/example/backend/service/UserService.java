package org.example.backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.TokenValidDto;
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

}
