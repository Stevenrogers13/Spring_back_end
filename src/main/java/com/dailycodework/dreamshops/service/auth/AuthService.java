package com.dailycodework.dreamshops.service.auth;

import com.dailycodework.dreamshops.dto.AuthResponse;
import com.dailycodework.dreamshops.dto.UserDto;
import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.exceptions.InvalidTokenException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.User;
import com.dailycodework.dreamshops.repository.UserRepository;
import com.dailycodework.dreamshops.request.CreateUserRequest;
import com.dailycodework.dreamshops.request.LoginRequest;
import com.dailycodework.dreamshops.request.RefreshTokenRequest;
import com.dailycodework.dreamshops.security.JwtService;
import com.dailycodework.dreamshops.service.user.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {
    private static final String TOKEN_TYPE = "Bearer";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final IUserService userService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final EntityMapper mapper;

    /** Public sign-up always creates a regular USER; admins are created by the bootstrap job or by another admin. */
    @Override
    public UserDto register(CreateUserRequest request) {
        return userService.createUser(request, Role.USER);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        // Throws BadCredentialsException (-> 401) for an unknown email or wrong password; the
        // same message is used for both so the response never reveals whether an account exists.
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return buildResponse(user, refreshTokenService.issue(user));
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(request.refreshToken());
        return buildResponse(rotation.user(), rotation.newRefreshToken());
    }

    @Override
    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    private AuthResponse buildResponse(User user, String refreshToken) {
        return new AuthResponse(
                jwtService.generateAccessToken(user),
                refreshToken,
                TOKEN_TYPE,
                jwtService.accessTokenTtlSeconds(),
                mapper.toUserDto(user));
    }
}
