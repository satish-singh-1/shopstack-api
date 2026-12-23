package e_commerce.com.user;

import e_commerce.com.auth.service.RefreshTokenService;
import e_commerce.com.common.enums.AuthProvider;
import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.user.dto.UpdateProfileRequest;
import e_commerce.com.user.dto.UserRequest;
import e_commerce.com.user.dto.UserResponse;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import e_commerce.com.user.service.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Unit Tests")
class UserServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserServiceImpl userService;

    private User admin;
    private User customer;

    @BeforeEach
    void setUp() {
        admin = User.builder()
                .id(1L)
                .name("Admin")
                .email("admin@shopstack.com")
                .role(Role.ROLE_ADMIN)
                .authProvider(AuthProvider.LOCAL)
                .active(true)
                .tokenVersion(0)
                .build();

        customer = User.builder()
                .id(2L)
                .name("John")
                .email("john@shopstack.com")
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .active(true)
                .tokenVersion(0)
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("createUser() - should normalize email, encode password, and assign ROLE_USER")
    void createUser_ValidRequest_CreatesNormalizedUser() {
        UserRequest req = new UserRequest();
        req.setName("  Priya  ");
        req.setEmail("  PRIYA@Shop.Com ");
        req.setPassword("Pass@123");

        given(userRepository.existsByEmail("priya@shop.com")).willReturn(false);
        given(passwordEncoder.encode("Pass@123")).willReturn("hashed");
        given(userRepository.save(any(User.class))).willAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(3L);
            return u;
        });

        UserResponse res = userService.createUser(req);

        assertThat(res.getId()).isEqualTo(3L);
        assertThat(res.getEmail()).isEqualTo("priya@shop.com");
        assertThat(res.getName()).isEqualTo("Priya");
        assertThat(res.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("updateProfile() - should update name and defaultAddress for authenticated user")
    void updateProfile_Authenticated_UpdatesFields() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john@shopstack.com", null, List.of())
        );

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setName("John Updated");
        req.setDefaultAddress("221B Baker St");

        given(userRepository.findByEmail("john@shopstack.com")).willReturn(Optional.of(customer));
        given(userRepository.save(customer)).willReturn(customer);

        UserResponse res = userService.updateProfile(req);

        assertThat(res.getName()).isEqualTo("John Updated");
        assertThat(res.getDefaultAddress()).isEqualTo("221B Baker St");
    }

    @Test
    @DisplayName("updateUserRole() & updateUserStatus() - should block self-change and revoke target tokens")
    void adminRoleAndStatusManagement_EnforcesGuardsAndRevocation() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@shopstack.com", null, List.of())
        );
        given(userRepository.findByEmail("admin@shopstack.com")).willReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.updateUserRole(1L, Role.ROLE_USER))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot modify their own role");

        assertThatThrownBy(() -> userService.updateUserStatus(1L, false))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot suspend their own account");

        given(userRepository.findById(2L)).willReturn(Optional.of(customer));
        given(userRepository.save(customer)).willReturn(customer);

        UserResponse suspended = userService.updateUserStatus(2L, false);
        assertThat(suspended.getActive()).isFalse();
        assertThat(customer.safeTokenVersion()).isEqualTo(1);
        then(refreshTokenService).should().deleteByUser(customer);
    }

    @Test
    @DisplayName("getCurrentUserProfile() - should throw UnauthorizedException when unauthenticated")
    void getCurrentUserProfile_Unauthenticated_ThrowsUnauthorized() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> userService.getCurrentUserProfile())
                .isInstanceOf(UnauthorizedException.class);
    }
}
