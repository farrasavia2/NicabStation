package com.nicabstation.security;

import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.enums.UserStatus;
import com.nicabstation.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserDetailService implements UserDetailsService {

    @Autowired
    UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        UserEntity user = userRepository
                .findByUsername(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        String[] roles = user.getRoles()
                .stream()
                .map(role -> role.getName().name())
                .toArray(String[]::new);

        return User.builder()
                .username(user.getUsername())
                .password(user.getPasswordHash())
                .roles(roles)
                .disabled(user.getStatus() != UserStatus.ACTIVE)
                .build();
    }
}
