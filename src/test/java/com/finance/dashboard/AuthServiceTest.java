package com.finance.dashboard;

import com.finance.dashboard.dto.request.ChangePasswordRequest;
import com.finance.dashboard.dto.request.LoginRequest;
import com.finance.dashboard.dto.response.AuthResponse;
import com.finance.dashboard.entity.Role;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.exception.InvalidOperationException;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.security.JwtTokenProvider;
import com.finance.dashboard.service.UserService;
import com.finance.dashboard.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider tokenProvider;
    @Mock private UserRepository userRepository;
    @Mock private UserService userService;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthServiceImpl authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .fullName("Test User")
                .email("test@finance.com")
                .password("$2a$12$hashedPassword")
                .role(Role.ACCOUNTANT)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("Login returns AuthResponse with JWT token on valid credentials")
    void login_ValidCredentials_ReturnsAuthResponse() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setEmail("test@finance.com");
        request.setPassword("Password@123");

        when(authenticationManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken("test@finance.com", "Password@123"));
        when(userRepository.findByEmail("test@finance.com")).thenReturn(Optional.of(testUser));
        when(tokenProvider.generateToken(anyString(), anyString(), anyLong()))
                .thenReturn("mock.jwt.token");
        when(tokenProvider.getExpirationMs()).thenReturn(86400000L);

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mock.jwt.token");
        assertThat(response.getEmail()).isEqualTo("test@finance.com");
        assertThat(response.getRole()).isEqualTo(Role.ACCOUNTANT);
        assertThat(response.getTokenType()).isEqualTo("Bearer");

        verify(userService).updateLastLogin(1L);
    }

    @Test
    @DisplayName("Login throws BadCredentialsException on wrong password")
    void login_InvalidCredentials_ThrowsBadCredentialsException() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setEmail("test@finance.com");
        request.setPassword("wrongpassword");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act & Assert
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("Change password succeeds when current password matches")
    void changePassword_ValidCurrentPassword_Succeeds() {
        // Arrange
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("OldPass@123");
        request.setNewPassword("NewPass@456");

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("OldPass@123", testUser.getPassword())).thenReturn(true);
        when(passwordEncoder.matches("NewPass@456", testUser.getPassword())).thenReturn(false);
        when(passwordEncoder.encode("NewPass@456")).thenReturn("$2a$12$newHashedPassword");

        // Act
        assertThatCode(() -> authService.changePassword(1L, request)).doesNotThrowAnyException();

        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Change password fails when current password does not match")
    void changePassword_WrongCurrentPassword_ThrowsInvalidOperationException() {
        // Arrange
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("WrongPass@123");
        request.setNewPassword("NewPass@456");

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("WrongPass@123", testUser.getPassword())).thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> authService.changePassword(1L, request))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("Current password is incorrect");
    }

    @Test
    @DisplayName("Change password fails when new password is same as current")
    void changePassword_SamePassword_ThrowsInvalidOperationException() {
        // Arrange
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("SamePass@123");
        request.setNewPassword("SamePass@123");

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("SamePass@123", testUser.getPassword())).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> authService.changePassword(1L, request))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("different from the current password");
    }
}
