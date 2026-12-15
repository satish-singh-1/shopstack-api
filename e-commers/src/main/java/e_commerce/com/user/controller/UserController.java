package e_commerce.com.user.controller;

import e_commerce.com.common.enums.Role;
import e_commerce.com.common.response.ApiResponse;
import e_commerce.com.user.dto.UpdateProfileRequest;
import e_commerce.com.user.dto.UserRequest;
import e_commerce.com.user.dto.UserResponse;
import e_commerce.com.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** Create a user — ADMIN ONLY */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody UserRequest request
    ) {
        UserResponse response = userService.createUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "User created successfully",
                        response
                ));
    }

    /** Get currently authenticated user's profile */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile() {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Profile fetched successfully",
                        userService.getCurrentUserProfile()
                )
        );
    }

    /** Update currently authenticated user's profile */
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Profile updated successfully",
                        userService.updateProfile(request)
                )
        );
    }

    /** Get all users — ADMIN ONLY */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Users fetched successfully",
                        userService.getAllUsers()
                )
        );
    }

    /** Update user role — ADMIN ONLY */
    @PatchMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserRole(
            @PathVariable Long userId,
            @RequestParam Role role
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "User role updated successfully",
                        userService.updateUserRole(userId, role)
                )
        );
    }

    /** Activate or suspend a user account — ADMIN ONLY */
    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable Long userId,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        active ? "User account activated" : "User account suspended",
                        userService.updateUserStatus(userId, active)
                )
        );
    }
}
