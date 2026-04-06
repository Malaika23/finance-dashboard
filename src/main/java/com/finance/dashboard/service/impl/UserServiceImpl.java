package com.finance.dashboard.service.impl;

import com.finance.dashboard.dto.request.CreateUserRequest;
import com.finance.dashboard.dto.request.UpdateUserRequest;
import com.finance.dashboard.dto.response.PagedResponse;
import com.finance.dashboard.dto.response.UserResponse;
import com.finance.dashboard.entity.Role;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.exception.DuplicateResourceException;
import com.finance.dashboard.exception.InvalidOperationException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.AuditService;
import com.finance.dashboard.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request, Long actorId) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "A user with email '" + request.getEmail() + "' already exists.");
        }

        // SUPER_ADMIN role can only be assigned by another SUPER_ADMIN.
        // That restriction is enforced at the controller level via @PreAuthorize.

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .phone(request.getPhone())
                .department(request.getDepartment())
                .active(true)
                .build();

        User saved = userRepository.save(user);

        auditService.log(actorId, resolveActorRole(actorId),
                "USER", saved.getId(), "CREATE", null, saved.getEmail(), null);

        log.info("User created: id={}, email={}, role={}", saved.getId(), saved.getEmail(), saved.getRole());
        return UserResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return UserResponse.from(findUserOrThrow(id));
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request, Long actorId) {
        User user = findUserOrThrow(id);
        String before = user.getEmail() + "|" + user.getRole();

        if (request.getFullName() != null)   user.setFullName(request.getFullName());
        if (request.getRole() != null)       user.setRole(request.getRole());
        if (request.getActive() != null)     user.setActive(request.getActive());
        if (request.getPhone() != null)      user.setPhone(request.getPhone());
        if (request.getDepartment() != null) user.setDepartment(request.getDepartment());

        User saved = userRepository.save(user);

        auditService.log(actorId, resolveActorRole(actorId),
                "USER", saved.getId(), "UPDATE", before,
                saved.getFullName() + "|" + saved.getRole(), null);

        return UserResponse.from(saved);
    }

    @Override
    @Transactional
    public void deactivateUser(Long id, Long actorId) {
        User user = findUserOrThrow(id);
        if (!user.isActive()) {
            throw new InvalidOperationException("User is already inactive.");
        }
        user.setActive(false);
        userRepository.save(user);

        auditService.log(actorId, resolveActorRole(actorId),
                "USER", id, "DEACTIVATE", "active=true", "active=false", null);
        log.info("User deactivated: id={} by actorId={}", id, actorId);
    }

    @Override
    @Transactional
    public void activateUser(Long id, Long actorId) {
        User user = findUserOrThrow(id);
        if (user.isActive()) {
            throw new InvalidOperationException("User is already active.");
        }
        user.setActive(true);
        userRepository.save(user);

        auditService.log(actorId, resolveActorRole(actorId),
                "USER", id, "ACTIVATE", "active=false", "active=true", null);
        log.info("User activated: id={} by actorId={}", id, actorId);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> listUsers(Role role, Boolean active, String search,
                                                  int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<UserResponse> result = userRepository
                .findWithFilters(role, active, search, pageable)
                .map(UserResponse::from);
        return PagedResponse.from(result);
    }

    @Override
    @Transactional
    public void updateLastLogin(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    /**
     * Resolves the actor's role for audit logging.
     * Falls back to VIEWER if the actor isn't found (shouldn't happen in practice).
     */
    private Role resolveActorRole(Long actorId) {
        return userRepository.findById(actorId)
                .map(User::getRole)
                .orElse(Role.VIEWER);
    }
}
