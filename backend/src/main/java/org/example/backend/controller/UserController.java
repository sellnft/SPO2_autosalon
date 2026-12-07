package org.example.backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.UserMeResponse;
import org.example.backend.dto.UserRequestLoginDto;
import org.example.backend.dto.UserRequestRegisterDto;
import org.example.backend.dto.UserResponseLoginDto;
import org.example.backend.dto.UserResponseRegisterDto;
import org.example.backend.dto.UserValidationRequestDto;
import org.example.backend.model.UserEntity;
import org.example.backend.repository.UserRepository;
import org.example.backend.security.RefreshTokenService;
import org.example.backend.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<UserResponseRegisterDto> registerUser(@Valid @RequestBody UserRequestRegisterDto request) {
        UserResponseRegisterDto dto = userService.registerNewUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    // штука, чекающая логин и пароль на существование
    @PostMapping("/register/validate-existance")
    public ResponseEntity<Void> validateBeforeAdd(@RequestBody UserValidationRequestDto request){
        userService.validateBeforeAdd(request.login(), request.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponseLoginDto> login(@RequestBody UserRequestLoginDto request) {
        UserResponseLoginDto response = userService.loginUser(request.login(), request.password());
        return ResponseEntity.ok(response);
    }
    @GetMapping("/me")
    public ResponseEntity<UserMeResponse> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String login = authentication.getName();

        UserEntity user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + login));

        return ResponseEntity.ok(UserMeResponse.from(user));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserMeResponse> uploadAvatar(
            Authentication authentication,
            @RequestParam("file") MultipartFile file
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserMeResponse response = userService.updateAvatar(authentication.getName(), file);
        return ResponseEntity.ok(response);
    }


}
