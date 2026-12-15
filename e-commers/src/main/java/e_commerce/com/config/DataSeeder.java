package e_commerce.com.config;

import e_commerce.com.category.entity.Category;
import e_commerce.com.category.repository.CategoryRepository;
import e_commerce.com.common.enums.CouponType;
import e_commerce.com.common.enums.Role;
import e_commerce.com.coupon.entity.Coupon;
import e_commerce.com.coupon.repository.CouponRepository;
import e_commerce.com.product.entity.Product;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedCatalog();
        seedCoupons();
    }

    private void seedUsers() {
        if (!userRepository.existsByEmail("admin@shopstack.com")) {
            userRepository.save(User.builder()
                    .name("ShopStack Admin")
                    .email("admin@shopstack.com")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role(Role.ROLE_ADMIN)
                    .build());
            log.info("Seeded demo admin: admin@shopstack.com");
        }

        if (!userRepository.existsByEmail("user@shopstack.com")) {
            userRepository.save(User.builder()
                    .name("Demo Customer")
                    .email("user@shopstack.com")
                    .password(passwordEncoder.encode("User@123"))
                    .role(Role.ROLE_USER)
                    .build());
            log.info("Seeded demo customer: user@shopstack.com");
        }
    }

    private void seedCatalog() {
        if (categoryRepository.count() > 0 || productRepository.count() > 0) {
            return;
        }

        Category electronics = categoryRepository.save(Category.builder()
                .name("Electronics")
                .description("Audio, wearables, laptops, and everyday tech essentials")
                .active(true)
                .build());

        Category fashion = categoryRepository.save(Category.builder()
                .name("Fashion")
                .description("Minimal apparel, sneakers, and daily carry accessories")
                .active(true)
                .build());

        Category home = categoryRepository.save(Category.builder()
                .name("Home & Desk")
                .description("Ergonomic workspace gear and modern home accents")
                .active(true)
                .build());

        Category books = categoryRepository.save(Category.builder()
                .name("Books")
                .description("Software engineering, architecture, and design reads")
                .active(true)
                .build());

        productRepository.saveAll(List.of(
                Product.builder()
                        .name("Studio ANC Headphones")
                        .description("Wireless over-ear headphones with active noise cancellation and 40-hour battery life.")
                        .price(new BigDecimal("149.99"))
                        .stock(24)
                        .imageUrl("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(electronics)
                        .build(),
                Product.builder()
                        .name("Mechanical Keychron-Style Keyboard")
                        .description("Hot-swappable 75% wireless mechanical keyboard with tactile switches and RGB backlight.")
                        .price(new BigDecimal("119.00"))
                        .stock(18)
                        .imageUrl("https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(electronics)
                        .build(),
                Product.builder()
                        .name("Smart Fitness Watch Pro")
                        .description("AMOLED display smartwatch with heart-rate tracking, GPS, and 7-day battery.")
                        .price(new BigDecimal("199.50"))
                        .stock(15)
                        .imageUrl("https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(electronics)
                        .build(),
                Product.builder()
                        .name("Minimalist Everyday Backpack")
                        .description("Water-resistant 20L commuter backpack with padded 16-inch laptop sleeve.")
                        .price(new BigDecimal("79.99"))
                        .stock(32)
                        .imageUrl("https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Classic Canvas Sneakers")
                        .description("Breathable organic canvas low-top sneakers with cushioned memory foam insole.")
                        .price(new BigDecimal("64.00"))
                        .stock(40)
                        .imageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Warm LED Desk Lamp")
                        .description("Dimmable anodized aluminum desk lamp with USB-C charging port.")
                        .price(new BigDecimal("54.99"))
                        .stock(28)
                        .imageUrl("https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(home)
                        .build(),
                Product.builder()
                        .name("Ceramic Pour-Over Coffee Set")
                        .description("Hand-glazed matte ceramic dripper and server for clean morning brews.")
                        .price(new BigDecimal("42.50"))
                        .stock(20)
                        .imageUrl("https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(home)
                        .build(),
                Product.builder()
                        .name("Designing Data-Intensive Applications")
                        .description("Essential guide to scalable, reliable, and maintainable backend systems architecture.")
                        .price(new BigDecimal("45.00"))
                        .stock(35)
                        .imageUrl("https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&w=800&q=80")
                        .active(true)
                        .category(books)
                        .build()
        ));
        log.info("Seeded 4 categories and 8 sample products");
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) {
            return;
        }

        couponRepository.saveAll(List.of(
                Coupon.builder()
                        .code("WELCOME10")
                        .discountType(CouponType.PERCENTAGE)
                        .discountValue(new BigDecimal("10.00"))
                        .minOrderAmount(new BigDecimal("50.00"))
                        .maxDiscountAmount(new BigDecimal("50.00"))
                        .expiryDate(LocalDateTime.now().plusYears(1))
                        .usageLimit(1000)
                        .usedCount(0)
                        .active(true)
                        .build(),
                Coupon.builder()
                        .code("FLAT20")
                        .discountType(CouponType.FIXED_AMOUNT)
                        .discountValue(new BigDecimal("20.00"))
                        .minOrderAmount(new BigDecimal("100.00"))
                        .expiryDate(LocalDateTime.now().plusYears(1))
                        .usageLimit(500)
                        .usedCount(0)
                        .active(true)
                        .build()
        ));
        log.info("Seeded sample coupons: WELCOME10, FLAT20");
    }
}
