package org.example.backend.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AiChatRequestDto(
        @NotEmpty(message = "Передайте хотя бы одно сообщение")
        @Size(max = 12, message = "В истории может быть не более 12 сообщений")
        List<@Valid AiMessageDto> messages,

        @NotBlank
        @Pattern(
                regexp = "general|car-selection|maintenance|inspection",
                message = "Неизвестный режим помощника"
        )
        String topic
) {}
