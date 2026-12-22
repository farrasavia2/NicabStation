package com.nicabstation.auth.service.impl;

import com.nicabstation.auth.service.AuthService;
import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.user.dto.RegisterRequest;
import com.nicabstation.user.dto.RegisterResponse;
import com.nicabstation.user.entity.RoleEntity;
import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.enums.RoleName;
import com.nicabstation.user.enums.UserStatus;
import com.nicabstation.user.repository.RoleRepository;
import com.nicabstation.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    UserRepository userRepository;
    @Autowired
    RoleRepository roleRepository;
    @Autowired
    PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request){

        String username = request.username()
                .toLowerCase(Locale.ROOT);

        String email = request.email()
                .toLowerCase(Locale.ROOT);

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72){
            throw new BusinessException(
                    "INVALID PASSWORD",
                    "Password cannot be exceed 72 character",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (userRepository.existsByUsername(username)){
            throw new BusinessException(
                    "USERNAME ALREADY EXIST",
                    "Username already registered",
                    HttpStatus.CONFLICT
            );
        }

        if (userRepository.existsByEmail(email)){
            throw new BusinessException(
                    "EMAIL ALREADY EXIST",
                    "Email already registered",
                    HttpStatus.CONFLICT
            );
        }

        RoleEntity buyerRole = roleRepository
                .findByName(RoleName.BUYER)
                .orElseThrow(() ->
                        new IllegalStateException("BUYER role not found")
                );

        UserEntity user = new UserEntity();

        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setStatus(UserStatus.ACTIVE);
        user.getRoles().add(buyerRole);

        UserEntity savedUser = userRepository.saveAndFlush(user);

        Set<String> roles = savedUser.getRoles()
                .stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toUnmodifiableSet());

        return  new RegisterResponse(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getFullName(),
                roles
        );
    }
}
