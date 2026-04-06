package com.finance.dashboard.service;

import com.finance.dashboard.dto.request.ChangePasswordRequest;
import com.finance.dashboard.dto.request.LoginRequest;
import com.finance.dashboard.dto.response.AuthResponse;

public interface AuthService {

    /**
     * Authenticates a user by email and password.
     * Returns a JWT token on success.
     * Throws BadCredentialsException if credentials are wrong.
     * Throws DisabledException if the account is inactive.
     */
    AuthResponse login(LoginRequest request);

    /**
     * Allows the currently authenticated user to change their own password.
     * Verifies the current password before applying the new one.
     */
    void changePassword(Long userId, ChangePasswordRequest request);
}
