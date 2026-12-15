package e_commerce.com;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import e_commerce.com.common.enums.Role;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("E-Commerce End-to-End Integration Tests")
class EcommerceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUpUsers() throws Exception {
        userRepository.save(User.builder()
                .name("Admin User")
                .email("admin@shop.com")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ROLE_ADMIN)
                .build());

        adminToken = loginAndGetToken("admin@shop.com", "admin123");

        // Register regular user via public endpoint (strong password required)
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Customer One",
                                  "email": "customer@shop.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.emailVerified").value(false))
                .andReturn();

        String verifyOtp = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .path("data").path("devVerificationOtp").asText();

        userToken = loginAndGetToken("customer@shop.com", "Password123");

        // Verify email with OTP
        mockMvc.perform(post("/api/auth/verify-email")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"otp\":\"%s\"}", verifyOtp)))
                .andExpect(status().isOk());

        // Check active sessions endpoint requires auth and lists current session
        mockMvc.perform(get("/api/auth/sessions")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """, email, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("Full purchase flow: admin creates catalog & coupon -> user buys, pays, gets notified -> admin dashboard updates")
    void fullPurchaseAndAdminLifecycle() throws Exception {
        // 1. Regular user cannot create category (403 Forbidden)
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Books", "description": "All books" }
                                """))
                .andExpect(status().isForbidden());

        // 2. Admin creates category
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Electronics", "description": "Gadgets" }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 3. Admin creates product (stock = 5, price = 100.00)
        MvcResult prodRes = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "name": "Wireless Mouse",
                                  "description": "Ergonomic mouse",
                                  "price": 100.00,
                                  "stock": 5,
                                  "categoryId": %d
                                }
                                """, categoryId)))
                .andExpect(status().isCreated())
                .andReturn();
        long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 4. Admin creates coupon SAVE10 (10% off)
        mockMvc.perform(post("/api/coupons")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SAVE10",
                                  "discountType": "PERCENTAGE",
                                  "discountValue": 10
                                }
                                """))
                .andExpect(status().isCreated());

        // 5. User adds 2 mice to cart
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                { "productId": %d, "quantity": 2 }
                                """, productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2));

        // 6. User places order with SAVE10 & Idempotency-Key -> total should be 200 - 20 = 180.00
        MvcResult orderRes = mockMvc.perform(post("/api/orders/create")
                        .header("Authorization", "Bearer " + userToken)
                        .header("Idempotency-Key", "checkout-e2e-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shippingAddress": "42 Baker Street",
                                  "couponCode": "SAVE10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.discountAmount").value(20.0))
                .andExpect(jsonPath("$.data.totalAmount").value(180.0))
                .andReturn();
        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Duplicate checkout with same Idempotency-Key returns same order without error
        mockMvc.perform(post("/api/orders/create")
                        .header("Authorization", "Bearer " + userToken)
                        .header("Idempotency-Key", "checkout-e2e-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shippingAddress": "42 Baker Street",
                                  "couponCode": "SAVE10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(orderId));

        // 7. Verify product stock decremented from 5 to 3
        mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stock").value(3));

        // 8. User processes payment
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "orderId": %d,
                                  "paymentMethod": "CARD"
                                }
                                """, orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.amount").value(180.0));

        // 9. User received ORDER_PLACED and PAYMENT_SUCCESS notifications
        MvcResult notifRes = mockMvc.perform(get("/api/notifications/unread")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode notifs = objectMapper.readTree(notifRes.getResponse().getContentAsString()).path("data");
        assertThat(notifs.size()).isEqualTo(2);

        // 10. User fetches own profile
        mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("customer@shop.com"));

        // 11. Admin checks dashboard stats
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalOrders").value(1))
                .andExpect(jsonPath("$.data.totalRevenue").value(180.0));

        // 12. Security checks: unauthenticated request returns structured JSON 401
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        // 13. Non-admin cannot access user management (403 Forbidden)
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // 14. Logout-all immediately invalidates existing JWT access tokens
        mockMvc.perform(post("/api/auth/logout-all")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());

        // 15. Re-authenticate cleanly and verify Admin suspend invalidates new JWT immediately
        String freshUserToken = loginAndGetToken("customer@shop.com", "Password123");
        User customer = userRepository.findByEmail("customer@shop.com").orElseThrow();

        mockMvc.perform(patch("/api/users/" + customer.getId() + "/status")
                        .param("active", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + freshUserToken))
                .andExpect(status().isUnauthorized());

        // 16. Public OAuth2 providers discovery endpoint returns status cleanly
        mockMvc.perform(get("/api/auth/oauth2/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.google").isBoolean())
                .andExpect(jsonPath("$.data.github").isBoolean());

        // 17. Search matches description & supports sorting
        mockMvc.perform(post("/api/products/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "ergonomic",
                                  "active": true,
                                  "sortBy": "price",
                                  "sortDir": "asc"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // 18. Verified purchase review is flagged verifiedPurchase = true
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + freshUserToken) // note: customer was suspended in step 15
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"productId\":%d,\"rating\":5,\"comment\":\"Great mouse!\"}", productId)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/users/" + customer.getId() + "/status")
                        .param("active", "true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String reactivatedToken = loginAndGetToken("customer@shop.com", "Password123");
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + reactivatedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"productId\":%d,\"rating\":5,\"comment\":\"Great mouse!\"}", productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verifiedPurchase").value(true));

        // 19. Public coupon validation works for guest cart preview without login, while checkout requires login
        mockMvc.perform(get("/api/coupons/validate")
                        .param("code", "SAVE10")
                        .param("orderAmount", "100.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountAmount").value(10.0));

        mockMvc.perform(post("/api/orders/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "shippingAddress": "42 Baker Street" }
                                """))
                .andExpect(status().isUnauthorized());
    }
}
