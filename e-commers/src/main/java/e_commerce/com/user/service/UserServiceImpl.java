package e_commerce.com.user.service;

import e_commerce.com.auth.service.RefreshTokenService;
import e_commerce.com.common.enums.AuthProvider;
import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.ResourceNotFoundException;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.common.util.SecurityUtils;
import e_commerce.com.user.dto.UpdateProfileRequest;
import e_commerce.com.user.dto.UserRequest;
import e_commerce.com.user.dto.UserResponse;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    @Override
    public UserResponse createUser(UserRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("Email already exists");
        }
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(encodedPassword)
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(false)
                .failedLoginAttempts(0)
                .tokenVersion(0)
                .active(true)
                .build();
        User savedUser = userRepository.save(user);

        return mapToResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        return mapToResponse(getAuthenticatedUser());
    }

    @Override
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = getAuthenticatedUser();
        user.setName(request.getName().trim());
        if (request.getDefaultAddress() != null) {
            user.setDefaultAddress(request.getDefaultAddress().trim());
        }
        return mapToResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public UserResponse updateUserRole(Long userId, Role role) {
        User admin = getAuthenticatedUser();
        if (admin.getId().equals(userId)) {
            throw new BadRequestException("Administrators cannot modify their own role");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        target.setRole(role);
        target.incrementTokenVersion();
        User saved = userRepository.save(target);
        refreshTokenService.deleteByUser(saved);
        return mapToResponse(saved);
    }

    @Override
    public UserResponse updateUserStatus(Long userId, boolean active) {
        User admin = getAuthenticatedUser();
        if (admin.getId().equals(userId)) {
            throw new BadRequestException("Administrators cannot suspend their own account");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        target.setActive(active);
        if (active) {
            target.setFailedLoginAttempts(0);
            target.setLockedUntil(null);
        } else {
            target.incrementTokenVersion();
            refreshTokenService.deleteByUser(target);
        }
        return mapToResponse(userRepository.save(target));
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        if (email == null) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserResponse mapToResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .authProvider((user.getAuthProvider() != null ? user.getAuthProvider() : AuthProvider.LOCAL).name())
                .avatarUrl(user.getAvatarUrl())
                .defaultAddress(user.getDefaultAddress())
                .emailVerified(Boolean.TRUE.equals(user.getEmailVerified()))
                .active(!Boolean.FALSE.equals(user.getActive()))
                .build();
    }
}
