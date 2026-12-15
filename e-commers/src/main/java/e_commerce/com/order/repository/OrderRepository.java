package e_commerce.com.order.repository;

import e_commerce.com.common.enums.OrderStatus;
import e_commerce.com.common.enums.PaymentStatus;
import e_commerce.com.order.entity.Order;
import e_commerce.com.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByUserAndIdempotencyKey(User user, String idempotencyKey);

    List<Order> findByUser(User user);

    Page<Order> findByUserOrderByOrderDateDesc(User user, Pageable pageable);

    Page<Order> findAllByOrderByOrderDateDesc(Pageable pageable);

    List<Order> findByOrderStatus(OrderStatus orderStatus);

    long countByOrderStatus(OrderStatus orderStatus);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = :status")
    BigDecimal sumTotalAmountByPaymentStatus(@Param("status") PaymentStatus status);

    @Query("""
            SELECT COUNT(o) > 0 FROM Order o JOIN o.orderItems oi
            WHERE o.user.id = :userId
              AND oi.product.id = :productId
              AND o.orderStatus <> e_commerce.com.common.enums.OrderStatus.CANCELLED
            """)
    boolean hasPurchasedProduct(@Param("userId") Long userId, @Param("productId") Long productId);
}
