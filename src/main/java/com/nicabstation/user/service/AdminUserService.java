package com.nicabstation.user.service;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.user.dto.UserRoleResponse;
import com.nicabstation.user.entity.RoleEntity;
import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.enums.RoleName;
import com.nicabstation.user.enums.UserStatus;
import com.nicabstation.user.repository.RoleRepository;
import com.nicabstation.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminUserService {

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserRoleResponse grantSellerRole(Long userId) {

        UserEntity user = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                "USER_NOT_FOUND",
                                "User not found",
                                HttpStatus.NOT_FOUND
                        )
                );

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(
                    "USER_NOT_ACTIVE",
                    "User must be active",
                    HttpStatus.CONFLICT
            );
        }

        RoleEntity sellerRole = roleRepository
                .findByName(RoleName.SELLER)
                .orElseThrow(() ->
                        new IllegalStateException("SELLER role not found")
                );

        userRepository.grantRole(
                user.getId(),
                sellerRole.getId()
        );

        UserEntity updatedUser = userRepository
                .findById(userId)
                .orElseThrow();

        Set<String> roles = updatedUser.getRoles()
                .stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toUnmodifiableSet());

        return new UserRoleResponse(
                updatedUser.getId(),
                updatedUser.getUsername(),
                roles
        );
    }
}
