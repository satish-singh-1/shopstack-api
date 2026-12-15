package e_commerce.com.user.service;

import e_commerce.com.common.enums.Role;
import e_commerce.com.user.dto.UpdateProfileRequest;
import e_commerce.com.user.dto.UserRequest;
import e_commerce.com.user.dto.UserResponse;

import java.util.List;

public interface UserService {

    UserResponse createUser(UserRequest request);

    UserResponse getCurrentUserProfile();

    UserResponse updateProfile(UpdateProfileRequest request);

    List<UserResponse> getAllUsers();

    UserResponse updateUserRole(Long userId, Role role);

    UserResponse updateUserStatus(Long userId, boolean active);
}
