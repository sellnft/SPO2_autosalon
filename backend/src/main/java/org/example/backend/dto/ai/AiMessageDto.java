package org.example.backend.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AiMessageDto(
        @NotBlank
        @Pattern(regexp = "user|assistant", message = "Допустимы только роли user и assistant")
        String role,

        @NotBlank
        @Size(max = 6000, message = "Сообщение не должно превышать 6000 символов")
        String content
) {}
