package org.example.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateDto(
        @Size(min = 1, max = 100) String firstName,
        @Size(min = 1, max = 100) String lastName,
        @Email @Size(min = 1, max = 254) String email,
        @Pattern(regexp = "^(?:\\+?[1-9]\\d{1,14})?$") String phone,
        @Size(max = 100) String city,
        @Size(max = 100) String telegram,
        @Size(max = 100) String whatsapp
) {}
