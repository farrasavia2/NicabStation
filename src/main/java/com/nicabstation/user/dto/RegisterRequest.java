package com.nicabstation.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Username is required")
        @Pattern(
                regexp = "^[a-zA-Z0-9_]{3,50}$",
                message = "Username must contain 3-50 letters, numbers or underscores"
        )
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Password is required")
        @Pattern(
                regexp = "^(?=.*[a-zA-Z])(?=.*[0-9]).+$",
                message = "Password must contain at least one letter and one number"
        )
        @Size(min = 8, max = 72, message = "Password must contain 8-72 characters")
        String password,

        @NotBlank(message = "Fullname is required")
        @Size(max = 150)
        String fullName
) {}
