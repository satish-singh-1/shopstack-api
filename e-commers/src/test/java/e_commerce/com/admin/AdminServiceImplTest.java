package e_commerce.com.admin;

import e_commerce.com.admin.dto.DashboardResponse;
import e_commerce.com.admin.service.AdminServiceImpl;
import e_commerce.com.category.repository.CategoryRepository;
import e_commerce.com.common.enums.OrderStatus;
import e_commerce.com.common.enums.PaymentStatus;
import e_commerce.com.order.repository.OrderRepository;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminService Unit Tests")
class AdminServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private CategoryRepository categoryRepository;

    @InjectMocks
    private AdminServiceImpl adminService;

    @Test
    @DisplayName("getDashboardStats() - should aggregate counts and paid revenue")
    void getDashboardStats_ReturnsAggregatedMetrics() {
        given(userRepository.count()).willReturn(15L);
        given(productRepository.count()).willReturn(42L);
        given(orderRepository.count()).willReturn(20L);
        given(categoryRepository.count()).willReturn(6L);
        given(orderRepository.sumTotalAmountByPaymentStatus(PaymentStatus.PAID))
                .willReturn(new BigDecimal("4999.50"));
        given(orderRepository.countByOrderStatus(OrderStatus.PENDING)).willReturn(3L);
        given(orderRepository.countByOrderStatus(OrderStatus.DELIVERED)).willReturn(14L);

        DashboardResponse stats = adminService.getDashboardStats();

        assertThat(stats.getTotalUsers()).isEqualTo(15L);
        assertThat(stats.getTotalProducts()).isEqualTo(42L);
        assertThat(stats.getTotalOrders()).isEqualTo(20L);
        assertThat(stats.getTotalCategories()).isEqualTo(6L);
        assertThat(stats.getTotalRevenue()).isEqualByComparingTo("4999.50");
        assertThat(stats.getPendingOrders()).isEqualTo(3L);
        assertThat(stats.getDeliveredOrders()).isEqualTo(14L);
    }

    @Test
    @DisplayName("getDashboardStats() - should default null revenue to ZERO")
    void getDashboardStats_NullRevenue_DefaultsToZero() {
        given(userRepository.count()).willReturn(0L);
        given(productRepository.count()).willReturn(0L);
        given(orderRepository.count()).willReturn(0L);
        given(categoryRepository.count()).willReturn(0L);
        given(orderRepository.sumTotalAmountByPaymentStatus(PaymentStatus.PAID)).willReturn(null);
        given(orderRepository.countByOrderStatus(OrderStatus.PENDING)).willReturn(0L);
        given(orderRepository.countByOrderStatus(OrderStatus.DELIVERED)).willReturn(0L);

        DashboardResponse stats = adminService.getDashboardStats();

        assertThat(stats.getTotalRevenue()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
