package com.nicabstation.user.dto;

import java.util.Set;

public record UserRoleResponse(

        Long userId,
        String username,
        Set<String> roles
) {}
