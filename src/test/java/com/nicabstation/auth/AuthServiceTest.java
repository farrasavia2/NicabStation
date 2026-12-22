package com.nicabstation.auth;

import com.nicabstation.auth.service.AuthService;
import com.nicabstation.user.dto.RegisterRequest;
import com.nicabstation.user.dto.RegisterResponse;
import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class AuthServiceTest {
    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldRegisterUserWithBuyerRole() {

        String username = "test_" +
                UUID.randomUUID().toString().substring(0, 8);

        String password = "DemoPassword123!";

        RegisterRequest request = new RegisterRequest(
                username,
                username + "@example.com",
                password,
                "Test User"
        );

        RegisterResponse response = authService.register(request);

        UserEntity user = userRepository
                .findByUsername(username)
                .orElseThrow();

        assertThat(response.id()).isNotNull();

        assertThat(response.roles()).containsExactly("BUYER");

        assertThat(user.getPasswordHash())
                .isNotEqualTo(password);

        assertThat(passwordEncoder.matches(
                password,
                user.getPasswordHash()
        )).isTrue();
    }
}
