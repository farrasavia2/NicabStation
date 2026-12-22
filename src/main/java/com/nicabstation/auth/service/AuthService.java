package com.nicabstation.auth.service;

import com.nicabstation.user.dto.RegisterRequest;
import com.nicabstation.user.dto.RegisterResponse;

public interface AuthService {
    RegisterResponse register(RegisterRequest request);
}
