package com.nicabstation.user.dto;

import java.util.Set;

public record RegisterResponse(
        Long id,
        String username,
        String email,
        String fullName,
        Set<String> roles
) {}
