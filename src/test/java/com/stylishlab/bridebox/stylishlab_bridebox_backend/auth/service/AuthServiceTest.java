package com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.service;

import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.dto.ForgotPasswordRequest;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.dto.LoginRequest;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.dto.LoginResponse;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.dto.ResetPasswordRequest;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.entity.PasswordResetToken;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.auth.repository.PasswordResetTokenRepository;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.common.dto.ApiResponse;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.common.enums.Role;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.security.JwtTokenProvider;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.user.entity.User;
import com.stylishlab.bridebox.stylishlab_bridebox_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApiResponse apiResponse;

    @InjectMocks
    private AuthService authService;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    private LoginRequest loginRequest;
    private User mockUser;
    private Authentication mockAuthentication;

    private PasswordResetToken mockToken;
    private ResetPasswordRequest resetRequest;

    @BeforeEach
    void setUp() {
        loginRequest = new LoginRequest("admin", "ADMIN");

        mockUser = new User();
        mockUser.setUsername("admin");
        mockUser.setRole(Role.ADMIN);
        mockAuthentication = mock(Authentication.class);

        resetRequest = new ResetPasswordRequest();
        resetRequest.setToken("eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJBRE1JTiIsInZlcnNpb24iOjAsImlhdCI6MTc3ODE3NTQ4NSwiZXhwIjoxNzc4MjYxODg1fQ.3qmrmroQFN-tCrWtn6J0LAEAjdHk9Evtl7dTV_tUBN6PDrXcz6RIGjOqD8OjRvEOKj7Xm--hzVQSBC8zgTXcPw");
    }
    @Test
    void login_Success_ShouldReturnLoginResponse() {
        // 1. Given (Mock behaviors)
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(mockAuthentication);

        when(tokenProvider.generateToken(mockAuthentication)).thenReturn("mock-jwt-token");

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(mockUser));

        // 2. When (Call the method)
        LoginResponse response = authService.login(loginRequest);
        String apiresponse = apiResponse.getMessage();
        // 3. Then (Assertions)
        assertNotNull(response);
        assertEquals("mock-jwt-token", response.getToken());
        assertEquals("Bearer", response.getType());
        assertEquals("admin", response.getUsername());
        assertEquals("ADMIN", response.getRole());

        // Verify calls
        verify(authenticationManager, times(1)).authenticate(any());
        verify(userRepository, times(1)).findByUsername("admin");
    }

    @Test
    void resetPassword_TokenExpired_ShouldThrowException() {
        // 1. Given: Token eka expired widiyata setup kireema
        String tokenStr = "expired-uuid-token";
        ResetPasswordRequest resetRequest = new ResetPasswordRequest(tokenStr, "newPassword123");

        User mockUser = User.builder().email("heshan@example.com").build();

        // Expiry date eka danata thapparayakata kalin wage danna (Past date)
        PasswordResetToken mockToken = PasswordResetToken.builder()
                .token(tokenStr)
                .user(mockUser)
                .expiryDate(LocalDateTime.now().minusSeconds(1))
                .build();

        // Repository call eka mock kireema
        when(tokenRepository.findByToken(tokenStr)).thenReturn(Optional.of(mockToken));

        // 2. When & Then
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.resetPassword(resetRequest);
        });

        // 3. Verifications
        assertEquals("Token has expired", exception.getMessage());

        // Token eka expired nam eka delete wenna ona (Oyage logic eke thiyena widiyata)
        verify(tokenRepository, times(1)).delete(mockToken);

        // User ge password eka update wenna (save wenna) baha
        verify(userRepository, never()).save(any(User.class));
      //  verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void testResetPassword() {
    }

    @Test
    void forgotPassword_UserNotFound_ThrowsException() {
        // Setup
        String email = "wrong@example.com";
        ForgotPasswordRequest request = new ForgotPasswordRequest(email);

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // Execute & Verify
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.forgotPassword(request);
        });

        assertEquals("User not found with this email", exception.getMessage());

        // Check: user nathnam anith ewa call wenna baha
        verify(tokenRepository, never()).delete(any());
    }
}