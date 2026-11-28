package com.dailycodework.dreamshops.service.auth;

import com.dailycodework.dreamshops.dto.AuthResponse;
import com.dailycodework.dreamshops.dto.UserDto;
import com.dailycodework.dreamshops.request.CreateUserRequest;
import com.dailycodework.dreamshops.request.LoginRequest;
import com.dailycodework.dreamshops.request.RefreshTokenRequest;

public interface IAuthService {
    UserDto register(CreateUserRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
