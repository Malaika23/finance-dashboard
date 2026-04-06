package com.finance.dashboard;

import com.finance.dashboard.dto.request.CreateUserRequest;
import com.finance.dashboard.dto.request.UpdateUserRequest;
import com.finance.dashboard.dto.response.UserResponse;
import com.finance.dashboard.entity.Role;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.exception.DuplicateResourceException;
import com.finance.dashboard.exception.InvalidOperationException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.AuditService;
import com.finance.dashboard.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Unit Tests")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    @InjectMocks
    private UserServiceImpl userService;

    private User adminUser;
    private User targetUser;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L).email("admin@finance.com").role(Role.ADMIN).active(true).build();

        targetUser = User.builder()
                .id(2L).fullName("John Doe").email("john@finance.com")
                .password("hashed").role(Role.VIEWER).active(true).build();
    }

    @Nested
    @DisplayName("createUser")
    class CreateUserTests {

        @Test
        @DisplayName("Creates user successfully when email is unique")
        void createUser_UniqueEmail_ReturnsUserResponse() {
            // Arrange
            CreateUserRequest request = new CreateUserRequest();
            request.setFullName("Jane Smith");
            request.setEmail("jane@finance.com");
            request.setPassword("Password@123");
            request.setRole(Role.ANALYST);

            when(userRepository.existsByEmail("jane@finance.com")).thenReturn(false);
            when(passwordEncoder.encode("Password@123")).thenReturn("hashed");
            when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                u = User.builder().id(3L).fullName(u.getFullName()).email(u.getEmail())
                        .role(u.getRole()).active(true).build();
                return u;
            });

            // Act
            UserResponse result = userService.createUser(request, 1L);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getFullName()).isEqualTo("Jane Smith");
            assertThat(result.getRole()).isEqualTo(Role.ANALYST);
            verify(auditService).log(eq(1L), eq(Role.ADMIN), eq("USER"), any(), eq("CREATE"), isNull(), any(), isNull());
        }

        @Test
        @DisplayName("Throws DuplicateResourceException when email already exists")
        void createUser_DuplicateEmail_ThrowsDuplicateResourceException() {
            // Arrange
            CreateUserRequest request = new CreateUserRequest();
            request.setEmail("john@finance.com");
            request.setPassword("Password@123");
            request.setRole(Role.VIEWER);

            when(userRepository.existsByEmail("john@finance.com")).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> userService.createUser(request, 1L))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("john@finance.com");
        }
    }

    @Nested
    @DisplayName("deactivateUser")
    class DeactivateUserTests {

        @Test
        @DisplayName("Deactivates an active user successfully")
        void deactivateUser_ActiveUser_SetsActiveFalse() {
            // Arrange
            when(userRepository.findById(2L)).thenReturn(Optional.of(targetUser));
            when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
            when(userRepository.save(any())).thenReturn(targetUser);

            // Act
            assertThatCode(() -> userService.deactivateUser(2L, 1L)).doesNotThrowAnyException();

            // Assert
            assertThat(targetUser.isActive()).isFalse();
        }

        @Test
        @DisplayName("Throws InvalidOperationException when user is already inactive")
        void deactivateUser_AlreadyInactive_ThrowsInvalidOperationException() {
            // Arrange
            targetUser.setActive(false);
            when(userRepository.findById(2L)).thenReturn(Optional.of(targetUser));

            // Act & Assert
            assertThatThrownBy(() -> userService.deactivateUser(2L, 1L))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("already inactive");
        }
    }

    @Nested
    @DisplayName("getUserById")
    class GetUserByIdTests {

        @Test
        @DisplayName("Returns UserResponse when user exists")
        void getUserById_ExistingId_ReturnsUserResponse() {
            when(userRepository.findById(2L)).thenReturn(Optional.of(targetUser));

            UserResponse result = userService.getUserById(2L);

            assertThat(result.getId()).isEqualTo(2L);
            assertThat(result.getEmail()).isEqualTo("john@finance.com");
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when user does not exist")
        void getUserById_NonExistingId_ThrowsResourceNotFoundException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.getUserById(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("updateUser")
    class UpdateUserTests {

        @Test
        @DisplayName("Updates only provided fields (partial update)")
        void updateUser_PartialFields_UpdatesOnlyProvidedFields() {
            // Arrange
            UpdateUserRequest request = new UpdateUserRequest();
            request.setFullName("John Updated");
            // role, phone, department left null — should not change

            when(userRepository.findById(2L)).thenReturn(Optional.of(targetUser));
            when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
            when(userRepository.save(any())).thenReturn(targetUser);

            // Act
            userService.updateUser(2L, request, 1L);

            // Assert — only fullName changed; role remains VIEWER
            assertThat(targetUser.getFullName()).isEqualTo("John Updated");
            assertThat(targetUser.getRole()).isEqualTo(Role.VIEWER);
        }
    }
}
