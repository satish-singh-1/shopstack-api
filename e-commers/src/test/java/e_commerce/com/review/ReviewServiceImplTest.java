package e_commerce.com.review;

import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.ResourceNotFoundException;
import e_commerce.com.order.repository.OrderRepository;
import e_commerce.com.product.entity.Product;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.review.dto.ReviewRequest;
import e_commerce.com.review.dto.ReviewResponse;
import e_commerce.com.review.entity.Review;
import e_commerce.com.review.repository.ReviewRepository;
import e_commerce.com.review.service.ReviewServiceImpl;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewService Unit Tests")
class ReviewServiceImplTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderRepository orderRepository;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private User user;
    private User otherUser;
    private User adminUser;
    private Product product;
    private Review review;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john@example.com", null, List.of())
        );

        user = User.builder().id(1L).name("John").email("john@example.com").role(Role.ROLE_USER).build();
        otherUser = User.builder().id(2L).name("Alice").email("alice@example.com").role(Role.ROLE_USER).build();
        adminUser = User.builder().id(3L).name("Admin").email("admin@example.com").role(Role.ROLE_ADMIN).build();
        product = Product.builder().id(10L).name("Wireless Mouse").build();
        review = Review.builder().id(100L).user(user).product(product).rating(5).comment("Excellent").build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("addReview() - should save review and flag verified purchase")
    void addReview_ValidPurchase_ReturnsVerifiedResponse() {
        ReviewRequest req = new ReviewRequest();
        req.setProductId(10L);
        req.setRating(5);
        req.setComment("Solid build");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(productRepository.findById(10L)).willReturn(Optional.of(product));
        given(reviewRepository.findByUserAndProduct(user, product)).willReturn(Optional.empty());
        given(reviewRepository.save(any(Review.class))).willAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(101L);
            return r;
        });
        given(orderRepository.hasPurchasedProduct(1L, 10L)).willReturn(true);

        ReviewResponse response = reviewService.addReview(req);

        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.isVerifiedPurchase()).isTrue();
        assertThat(response.getRating()).isEqualTo(5);
    }

    @Test
    @DisplayName("addReview() - should reject duplicate review for same product")
    void addReview_Duplicate_ThrowsBadRequest() {
        ReviewRequest req = new ReviewRequest();
        req.setProductId(10L);
        req.setRating(4);

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(productRepository.findById(10L)).willReturn(Optional.of(product));
        given(reviewRepository.findByUserAndProduct(user, product)).willReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.addReview(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already reviewed");
    }

    @Test
    @DisplayName("updateReview() - should deny updating another user's review with AccessDeniedException")
    void updateReview_DifferentOwner_ThrowsAccessDenied() {
        Review foreignReview = Review.builder().id(200L).user(otherUser).product(product).rating(3).build();
        ReviewRequest req = new ReviewRequest();
        req.setProductId(10L);
        req.setRating(1);

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(reviewRepository.findById(200L)).willReturn(Optional.of(foreignReview));

        assertThatThrownBy(() -> reviewService.updateReview(200L, req))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("only update your own");
    }

    @Test
    @DisplayName("deleteReview() - should deny non-owner non-admin and allow admin deletion")
    void deleteReview_ChecksOwnershipAndAdminOverride() {
        Review foreignReview = Review.builder().id(200L).user(otherUser).product(product).rating(2).build();

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(user));
        given(reviewRepository.findById(200L)).willReturn(Optional.of(foreignReview));

        assertThatThrownBy(() -> reviewService.deleteReview(200L))
                .isInstanceOf(AccessDeniedException.class);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@example.com", null, List.of())
        );
        given(userRepository.findByEmail("admin@example.com")).willReturn(Optional.of(adminUser));

        reviewService.deleteReview(200L);
        then(reviewRepository).should().delete(foreignReview);
    }

    @Test
    @DisplayName("getReviewsByProduct() - should throw ResourceNotFoundException when product missing")
    void getReviewsByProduct_MissingProduct_ThrowsNotFound() {
        given(productRepository.findById(999L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.getReviewsByProduct(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
