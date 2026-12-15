package e_commerce.com.order.service;

import e_commerce.com.order.dto.OrderRequest;
import e_commerce.com.order.dto.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {

    default OrderResponse createOrder(OrderRequest request) {
        return createOrder(request, null);
    }

    OrderResponse createOrder(OrderRequest request, String idempotencyKey);

    OrderResponse getOrderById(Long orderId);

    Page<OrderResponse> getMyOrders(Pageable pageable);

    Page<OrderResponse> getAllOrders(Pageable pageable);

    OrderResponse updateOrderStatus(Long orderId, String status);

    OrderResponse cancelOrder(Long orderId);
}
