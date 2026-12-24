package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/register. */
public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Size(max = 254, message = "Username is too long")
        @Pattern(regexp = "[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+", message = "Username must be a valid email address")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "\\+?[0-9]{10,15}", message = "Phone number must be 10 to 15 digits, optionally starting with +")
        String phoneNumber) {
}
