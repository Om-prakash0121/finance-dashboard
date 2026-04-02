package com.finance.dashboard.service;

import com.finance.dashboard.dto.request.CreateUserRequest;
import com.finance.dashboard.dto.request.UpdateUserRequest;
import com.finance.dashboard.dto.response.UserResponse;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.enums.Role;
import com.finance.dashboard.enums.UserStatus;
import com.finance.dashboard.exception.BusinessException;
import com.finance.dashboard.exception.DuplicateResourceException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
@DisplayName("UserService Tests")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private UserServiceImpl userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .fullName("Alice Admin")
                .email("alice@test.com")
                .password("encoded_password")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
    }

    // ── createUser ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("createUser: should create user successfully")
    void createUser_success() {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Alice Admin");
        request.setEmail("alice@test.com");
        request.setPassword("password123");
        request.setRole(Role.ADMIN);

        when(userRepository.existsByEmail("alice@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse result = userService.createUser(request);

        assertThat(result.getEmail()).isEqualTo("alice@test.com");
        assertThat(result.getRole()).isEqualTo(Role.ADMIN);
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("createUser: should throw DuplicateResourceException if email already exists")
    void createUser_duplicateEmail_throwsException() {
        CreateUserRequest request = new CreateUserRequest();
        request.setEmail("alice@test.com");

        when(userRepository.existsByEmail("alice@test.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("alice@test.com");

        verify(userRepository, never()).save(any());
    }

    // ── getUserById ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getUserById: should return user when found")
    void getUserById_found() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));

        UserResponse result = userService.getUserById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFullName()).isEqualTo("Alice Admin");
    }

    @Test
    @DisplayName("getUserById: should throw ResourceNotFoundException when not found")
    void getUserById_notFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ── updateUser ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateUser: should update fields selectively (null fields are ignored)")
    void updateUser_partialUpdate() {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setFullName("Alice Updated");
        // role and status left null → should not be overwritten

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        userService.updateUser(1L, request);

        verify(userRepository).save(argThat(u -> u.getFullName().equals("Alice Updated")));
    }

    @Test
    @DisplayName("updateUser: should update status to INACTIVE")
    void updateUser_setInactive() {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setStatus(UserStatus.INACTIVE);

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        userService.updateUser(1L, request);

        verify(userRepository).save(argThat(u -> u.getStatus() == UserStatus.INACTIVE));
    }

    // ── deleteUser ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteUser: should delete user when not self")
    void deleteUser_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));

        userService.deleteUser(1L, 2L); // requesting user is 2, deleting user 1

        verify(userRepository).delete(sampleUser);
    }

    @Test
    @DisplayName("deleteUser: should throw BusinessException when trying to delete self")
    void deleteUser_selfDeletion_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));

        assertThatThrownBy(() -> userService.deleteUser(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot delete your own account");

        verify(userRepository, never()).delete(any());
    }
}
