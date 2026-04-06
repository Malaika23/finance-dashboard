package com.finance.dashboard.service;

import com.finance.dashboard.dto.request.CreateUserRequest;
import com.finance.dashboard.dto.request.UpdateUserRequest;
import com.finance.dashboard.dto.response.PagedResponse;
import com.finance.dashboard.dto.response.UserResponse;
import com.finance.dashboard.entity.Role;

public interface UserService {

    UserResponse createUser(CreateUserRequest request, Long actorId);

    UserResponse getUserById(Long id);

    UserResponse updateUser(Long id, UpdateUserRequest request, Long actorId);

    void deactivateUser(Long id, Long actorId);

    void activateUser(Long id, Long actorId);

    PagedResponse<UserResponse> listUsers(Role role, Boolean active, String search, int page, int size);

    void updateLastLogin(Long userId);
}
