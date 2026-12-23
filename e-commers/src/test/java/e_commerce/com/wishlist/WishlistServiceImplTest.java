package e_commerce.com.wishlist;

import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.ResourceNotFoundException;
import e_commerce.com.product.entity.Product;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import e_commerce.com.wishlist.dto.WishlistRequest;
import e_commerce.com.wishlist.dto.WishlistResponse;
import e_commerce.com.wishlist.entity.Wishlist;
import e_commerce.com.wishlist.repository.WishlistRepository;
import e_commerce.com.wishlist.service.WishlistServiceImpl;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("WishlistService Unit Tests")
class WishlistServiceImplTest {

    @Mock private WishlistRepository wishlistRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private WishlistServiceImpl wishlistService;

    private User user;
    private Product product;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john@example.com", null, List.of())
        );

        user = User.builder().id(1L).name("John").email("john@example.com").role(Role.ROLE_USER).build();
        product = Product.builder().id(10L).name("USB-C Hub").price(new BigDecimal("49.99")).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("addToWishlist() - should save product to user's wishlist")
    void addToWishlist_ValidProduct_SavesItem() {
        WishlistRequest req = WishlistRequest.builder().productId(10L).build();
        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(productRepository.findById(10L)).willReturn(Optional.of(product));
        given(wishlistRepository.existsByUserAndProduct(user, product)).willReturn(false);
        given(wishlistRepository.save(any(Wishlist.class))).willAnswer(inv -> {
            Wishlist w = inv.getArgument(0);
            w.setId(5L);
            return w;
        });

        WishlistResponse response = wishlistService.addToWishlist(req);

        assertThat(response.getWishlistId()).isEqualTo(5L);
        assertThat(response.getProductId()).isEqualTo(10L);
        assertThat(response.getPrice()).isEqualByComparingTo("49.99");
    }

    @Test
    @DisplayName("addToWishlist() - should reject duplicate wishlist item")
    void addToWishlist_AlreadyExists_ThrowsBadRequest() {
        WishlistRequest req = WishlistRequest.builder().productId(10L).build();
        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(productRepository.findById(10L)).willReturn(Optional.of(product));
        given(wishlistRepository.existsByUserAndProduct(user, product)).willReturn(true);

        assertThatThrownBy(() -> wishlistService.addToWishlist(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("getWishlist() - should return user's wishlist items")
    void getWishlist_ReturnsMappedItems() {
        Wishlist entry = Wishlist.builder().id(5L).user(user).product(product).build();
        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(wishlistRepository.findByUser(user)).willReturn(List.of(entry));

        List<WishlistResponse> items = wishlistService.getWishlist();

        assertThat(items).hasSize(1);
        assertThat(items.get(0).getProductName()).isEqualTo("USB-C Hub");
    }

    @Test
    @DisplayName("removeFromWishlist() - should throw ResourceNotFoundException when item absent")
    void removeFromWishlist_MissingItem_ThrowsNotFound() {
        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(productRepository.findById(10L)).willReturn(Optional.of(product));
        given(wishlistRepository.findByUserAndProduct(user, product)).willReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.removeFromWishlist(10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Wishlist item not found");
    }
}
