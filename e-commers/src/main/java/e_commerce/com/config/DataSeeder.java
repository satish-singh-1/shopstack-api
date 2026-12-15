package e_commerce.com.config;

import e_commerce.com.category.entity.Category;
import e_commerce.com.category.repository.CategoryRepository;
import e_commerce.com.common.enums.*;
import e_commerce.com.coupon.entity.Coupon;
import e_commerce.com.coupon.repository.CouponRepository;
import e_commerce.com.notification.entity.Notification;
import e_commerce.com.notification.repository.NotificationRepository;
import e_commerce.com.order.entity.Order;
import e_commerce.com.order.entity.OrderItem;
import e_commerce.com.order.repository.OrderRepository;
import e_commerce.com.payment.entity.Payment;
import e_commerce.com.payment.repository.PaymentRepository;
import e_commerce.com.product.entity.Product;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.review.entity.Review;
import e_commerce.com.review.repository.ReviewRepository;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import e_commerce.com.wishlist.entity.Wishlist;
import e_commerce.com.wishlist.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final WishlistRepository wishlistRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        List<User> users = seedUsers();
        List<Product> products = seedCatalog();
        seedCoupons();
        seedReviews(users, products);
        seedOrdersAndEngagement(users, products);
    }

    private List<User> seedUsers() {
        User admin = getOrCreateUser("ShopStack Admin", "admin@shopstack.com", "Admin@123", Role.ROLE_ADMIN);
        User aarav = getOrCreateUser("Aarav Sharma", "user@shopstack.com", "User@123", Role.ROLE_USER);
        User priya = getOrCreateUser("Priya Verma", "priya.verma@shopstack.com", "User@123", Role.ROLE_USER);
        User rohan = getOrCreateUser("Rohan Mehta", "rohan.mehta@shopstack.com", "User@123", Role.ROLE_USER);
        User sneha = getOrCreateUser("Sneha Nair", "sneha.nair@shopstack.com", "User@123", Role.ROLE_USER);
        return List.of(admin, aarav, priya, rohan, sneha);
    }

    private User getOrCreateUser(String name, String email, String rawPassword, Role role) {
        return userRepository.findByEmail(email).orElseGet(() ->
                userRepository.save(User.builder()
                        .name(name)
                        .email(email)
                        .password(passwordEncoder.encode(rawPassword))
                        .role(role)
                        .emailVerified(true)
                        .failedLoginAttempts(0)
                        .build())
        );
    }

    private List<Product> seedCatalog() {
        if (categoryRepository.count() > 0 || productRepository.count() > 0) {
            return productRepository.findAll();
        }

        Category smartphones = categoryRepository.save(Category.builder()
                .name("Smartphones & Audio")
                .description("Flagship phones, ANC earbuds, wireless headphones, and portable speakers")
                .active(true)
                .build());

        Category laptops = categoryRepository.save(Category.builder()
                .name("Laptops & Peripherals")
                .description("Ultrabooks, mechanical keyboards, 4K monitors, and desk accessories")
                .active(true)
                .build());

        Category watches = categoryRepository.save(Category.builder()
                .name("Watches & Wearables")
                .description("AMOLED smartwatches, classic chronographs, and fitness bands")
                .active(true)
                .build());

        Category fashion = categoryRepository.save(Category.builder()
                .name("Fashion & Footwear")
                .description("Everyday sneakers, commuter backpacks, sunglasses, and outerwear")
                .active(true)
                .build());

        Category home = categoryRepository.save(Category.builder()
                .name("Home & Kitchen")
                .description("Espresso gear, smart lighting, ergonomic stands, and minimalist decor")
                .active(true)
                .build());

        Category fitness = categoryRepository.save(Category.builder()
                .name("Sports & Fitness")
                .description("Training gear, yoga mats, insulated flasks, and recovery tools")
                .active(true)
                .build());

        List<Product> saved = productRepository.saveAll(List.of(
                Product.builder()
                        .name("Sony WH-1000XM5 Wireless ANC Headphones")
                        .description("Industry-leading dual-processor noise cancellation, crystal-clear call quality, multipoint Bluetooth 5.2, and 30-hour battery with rapid USB-C charging.")
                        .price(new BigDecimal("329.00"))
                        .stock(19)
                        .imageUrl("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(smartphones)
                        .build(),
                Product.builder()
                        .name("AirPulse Pro ANC Earbuds (2nd Gen)")
                        .description("Adaptive transparency mode, spatial audio with dynamic head tracking, IP54 sweat resistance, and MagSafe charging case.")
                        .price(new BigDecimal("179.00"))
                        .stock(34)
                        .imageUrl("https://images.unsplash.com/photo-1590658268037-6bf12165a8df?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(smartphones)
                        .build(),
                Product.builder()
                        .name("JBL Flip 6 Waterproof Bluetooth Speaker")
                        .description("Bold two-way speaker system with deep passive bass radiators, IP67 dust/waterproofing, and 12 hours of nonstop playtime.")
                        .price(new BigDecimal("119.99"))
                        .stock(27)
                        .imageUrl("https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(smartphones)
                        .build(),
                Product.builder()
                        .name("Pixel-Grade 5G Smartphone (256GB)")
                        .description("6.7-inch 120Hz LTPO OLED display, 50MP triple pro camera system, titanium frame, and all-day adaptive battery.")
                        .price(new BigDecimal("799.00"))
                        .stock(4)
                        .imageUrl("https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(smartphones)
                        .build(),
                Product.builder()
                        .name("AeroBook Pro 14\" M-Series Ultrabook")
                        .description("16GB unified memory, 512GB NVMe SSD, Liquid Retina XDR display, MagSafe + Thunderbolt 4, and 18-hour battery life.")
                        .price(new BigDecimal("1399.00"))
                        .stock(8)
                        .imageUrl("https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(laptops)
                        .build(),
                Product.builder()
                        .name("Keychron K2 Pro Wireless Mechanical Keyboard")
                        .description("75% QMK/VIA programmable layout, hot-swappable tactile brown switches, PBT keycaps, and multi-device Bluetooth + USB-C.")
                        .price(new BigDecimal("109.00"))
                        .stock(22)
                        .imageUrl("https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(laptops)
                        .build(),
                Product.builder()
                        .name("MX Master 3S Ergonomic Wireless Mouse")
                        .description("8000 DPI Darkfield sensor tracks on glass, whisper-quiet clicks, MagSpeed electromagnetic scroll wheel, and USB-C quick charge.")
                        .price(new BigDecimal("94.50"))
                        .stock(31)
                        .imageUrl("https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(laptops)
                        .build(),
                Product.builder()
                        .name("UltraSharp 27\" 4K USB-C Hub Monitor")
                        .description("IPS Black panel with 98% DCI-P3 color accuracy, 90W USB-C power delivery, height-adjustable stand, and built-in RJ45.")
                        .price(new BigDecimal("489.00"))
                        .stock(3)
                        .imageUrl("https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(laptops)
                        .build(),
                Product.builder()
                        .name("Garmin-Style AMOLED Multisport Smartwatch")
                        .description("Sapphire lens, dual-band GPS, continuous heart-rate & HRV readiness tracking, offline music, and 12-day battery life.")
                        .price(new BigDecimal("299.00"))
                        .stock(14)
                        .imageUrl("https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(watches)
                        .build(),
                Product.builder()
                        .name("Nordic Minimalist Steel Chronograph")
                        .description("40mm brushed stainless steel case, Japanese quartz movement, sapphire crystal, and quick-release Italian leather strap.")
                        .price(new BigDecimal("165.00"))
                        .stock(21)
                        .imageUrl("https://images.unsplash.com/photo-1524805444758-089113d48a6d?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(watches)
                        .build(),
                Product.builder()
                        .name("AirFlex Running & Lifestyle Sneakers")
                        .description("Engineered knit upper, responsive dual-density EVA midsole, and high-grip rubber outsole built for all-day comfort.")
                        .price(new BigDecimal("114.00"))
                        .stock(29)
                        .imageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Bellroy Transit 20L Water-Resistant Backpack")
                        .description("Recycled woven fabric, padded 16\" laptop vault, hidden passport pocket, and breathable contoured shoulder straps.")
                        .price(new BigDecimal("139.00"))
                        .stock(17)
                        .imageUrl("https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Polarized Wayfarer Acetate Sunglasses")
                        .description("Handcrafted cellulose acetate frame with UV400 polarized lenses and anti-reflective inner coating.")
                        .price(new BigDecimal("68.00"))
                        .stock(45)
                        .imageUrl("https://images.unsplash.com/photo-1572635196237-14b3f281503f?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Merino Everyday Crewneck Jacket")
                        .description("Midweight merino-cotton blend overshirt with hidden side zip pockets and wrinkle-resistant finish.")
                        .price(new BigDecimal("89.00"))
                        .stock(25)
                        .imageUrl("https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fashion)
                        .build(),
                Product.builder()
                        .name("Barista Precision Pour-Over Coffee Kit")
                        .description("Borosilicate glass server, matte ceramic V60 dripper, gooseneck kettle thermometer, and 100 unbleached filters.")
                        .price(new BigDecimal("74.00"))
                        .stock(23)
                        .imageUrl("https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(home)
                        .build(),
                Product.builder()
                        .name("Anodized LED Architect Desk Lamp")
                        .description("Stepless brightness and 2700K-6500K color temperature control, asymmetric glare-free optics, and USB-C port.")
                        .price(new BigDecimal("64.99"))
                        .stock(30)
                        .imageUrl("https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(home)
                        .build(),
                Product.builder()
                        .name("Ceramic Aroma Ultrasonic Diffuser")
                        .description("Whisper-quiet 200ml stone-textured diffuser with ambient warm glow and auto shut-off timer.")
                        .price(new BigDecimal("49.00"))
                        .stock(36)
                        .imageUrl("https://images.unsplash.com/photo-1602928321679-560bb453f190?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(home)
                        .build(),
                Product.builder()
                        .name("HydroFlask 32oz Insulated Stainless Bottle")
                        .description("TempShield double-wall vacuum insulation keeps drinks icy for 24h or piping hot for 12h with leakproof flex cap.")
                        .price(new BigDecimal("39.95"))
                        .stock(52)
                        .imageUrl("https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fitness)
                        .build(),
                Product.builder()
                        .name("ProGrip 6mm Natural Cork Yoga Mat")
                        .description("Non-slip antimicrobial cork top layer over high-density tree rubber base with carrying strap included.")
                        .price(new BigDecimal("58.00"))
                        .stock(26)
                        .imageUrl("https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fitness)
                        .build(),
                Product.builder()
                        .name("Deep-Tissue Percussive Massage Gun")
                        .description("Brushless whisper-quiet motor, 5 speed levels up to 3200 RPM, 6 interchangeable heads, and hard travel case.")
                        .price(new BigDecimal("129.00"))
                        .stock(12)
                        .imageUrl("https://images.unsplash.com/photo-1517836357463-d25dfeac3438?auto=format&fit=crop&w=900&q=80")
                        .active(true)
                        .category(fitness)
                        .build()
        ));
        log.info("Seeded 6 categories and {} store products", saved.size());
        return saved;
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
                        .usedCount(14)
                        .active(true)
                        .build(),
                Coupon.builder()
                        .code("FLAT20")
                        .discountType(CouponType.FIXED_AMOUNT)
                        .discountValue(new BigDecimal("20.00"))
                        .minOrderAmount(new BigDecimal("100.00"))
                        .expiryDate(LocalDateTime.now().plusYears(1))
                        .usageLimit(500)
                        .usedCount(9)
                        .active(true)
                        .build(),
                Coupon.builder()
                        .code("FESTIVE15")
                        .discountType(CouponType.PERCENTAGE)
                        .discountValue(new BigDecimal("15.00"))
                        .minOrderAmount(new BigDecimal("150.00"))
                        .maxDiscountAmount(new BigDecimal("75.00"))
                        .expiryDate(LocalDateTime.now().plusMonths(6))
                        .usageLimit(300)
                        .usedCount(5)
                        .active(true)
                        .build()
        ));
    }

    private void seedReviews(List<User> users, List<Product> products) {
        if (reviewRepository.count() > 0 || products.size() < 12 || users.size() < 5) {
            return;
        }

        User aarav = users.get(1);
        User priya = users.get(2);
        User rohan = users.get(3);
        User sneha = users.get(4);

        reviewRepository.saveAll(List.of(
                Review.builder().user(priya).product(products.get(0)).rating(5)
                        .comment("Noise cancellation on flights is unreal and clamping force is super comfortable for 6+ hour work sessions.").build(),
                Review.builder().user(rohan).product(products.get(0)).rating(5)
                        .comment("Multipoint switching between my MacBook and phone works without hiccups. Worth every dollar.").build(),
                Review.builder().user(sneha).product(products.get(0)).rating(4)
                        .comment("Sound stage is clean and warm. Wish it folded completely flat like the XM4, otherwise 10/10.").build(),

                Review.builder().user(aarav).product(products.get(1)).rating(5)
                        .comment("Transparency mode sounds completely natural and the case easily lasts a full week of commuting.").build(),
                Review.builder().user(rohan).product(products.get(1)).rating(4)
                        .comment("Great fit during gym runs and solid mic clarity outdoors.").build(),

                Review.builder().user(priya).product(products.get(3)).rating(5)
                        .comment("120Hz OLED display is gorgeous and low-light photos come out sharp without over-sharpening.").build(),
                Review.builder().user(sneha).product(products.get(3)).rating(5)
                        .comment("Smooth software, fast fingerprint unlock, and easily gets 7+ hours of screen-on time.").build(),

                Review.builder().user(rohan).product(products.get(4)).rating(5)
                        .comment("Silent under heavy Docker + IntelliJ workloads and battery genuinely lasts a full workday.").build(),
                Review.builder().user(priya).product(products.get(4)).rating(5)
                        .comment("Display brightness and keyboard feel make it hard to go back to anything else.").build(),

                Review.builder().user(aarav).product(products.get(5)).rating(5)
                        .comment("Tactile brown switches feel crisp and PBT keycaps don't get shiny after months of coding.").build(),
                Review.builder().user(sneha).product(products.get(5)).rating(4)
                        .comment("Compact 75% layout frees up desk space; VIA remapping took two minutes.").build(),

                Review.builder().user(rohan).product(products.get(6)).rating(5)
                        .comment("Quiet clicks and the electromagnetic wheel makes scrolling long logs effortless.").build(),

                Review.builder().user(priya).product(products.get(8)).rating(5)
                        .comment("GPS locks in seconds and AMOLED screen stays readable even in midday sun.").build(),
                Review.builder().user(aarav).product(products.get(8)).rating(4)
                        .comment("Battery lasts ~10 days with daily workouts enabled.").build(),

                Review.builder().user(sneha).product(products.get(10)).rating(5)
                        .comment("True to size and super lightweight for 5K morning runs.").build(),
                Review.builder().user(rohan).product(products.get(10)).rating(4)
                        .comment("Clean silhouette that pairs easily with jeans or joggers.").build(),

                Review.builder().user(priya).product(products.get(11)).rating(5)
                        .comment("Fits a 16-inch laptop, charger pouch, and gym clothes without looking bulky.").build(),

                Review.builder().user(aarav).product(products.get(14)).rating(5)
                        .comment("Even extraction and the borosilicate server pours cleanly without dripping.").build(),

                Review.builder().user(sneha).product(products.get(17)).rating(5)
                        .comment("Keeps ice water cold through a whole summer hike.").build()
        ));
    }

    private void seedOrdersAndEngagement(List<User> users, List<Product> products) {
        if (orderRepository.count() > 0 || products.size() < 15 || users.size() < 3) {
            return;
        }

        User aarav = users.get(1); // Demo Customer (user@shopstack.com)
        User priya = users.get(2);

        // Order 1 for Aarav: DELIVERED & PAID
        Product headphones = products.get(0);
        Product lamp = products.get(15);
        BigDecimal o1Sub1 = headphones.getPrice();
        BigDecimal o1Sub2 = lamp.getPrice();
        BigDecimal o1Discount = new BigDecimal("39.40");
        BigDecimal o1Total = o1Sub1.add(o1Sub2).subtract(o1Discount);

        Order order1 = Order.builder()
                .orderNumber("ORD-2026-10421")
                .user(aarav)
                .totalAmount(o1Total)
                .couponCode("WELCOME10")
                .discountAmount(o1Discount)
                .orderStatus(OrderStatus.DELIVERED)
                .paymentStatus(PaymentStatus.PAID)
                .shippingAddress("402, Skylark Residency, Indiranagar, Bengaluru 560038")
                .build();
        order1.getOrderItems().add(OrderItem.builder()
                .order(order1).product(headphones).quantity(1).price(headphones.getPrice()).subtotal(o1Sub1).build());
        order1.getOrderItems().add(OrderItem.builder()
                .order(order1).product(lamp).quantity(1).price(lamp.getPrice()).subtotal(o1Sub2).build());
        orderRepository.save(order1);

        paymentRepository.save(Payment.builder()
                .order(order1)
                .amount(o1Total)
                .paymentMethod(PaymentMethod.UPI)
                .paymentStatus(PaymentStatus.PAID)
                .transactionId("UPI-982451039482")
                .build());

        // Order 2 for Aarav: SHIPPED & PAID
        Product keyboard = products.get(5);
        BigDecimal o2Total = keyboard.getPrice().subtract(new BigDecimal("20.00"));
        Order order2 = Order.builder()
                .orderNumber("ORD-2026-10894")
                .user(aarav)
                .totalAmount(o2Total)
                .couponCode("FLAT20")
                .discountAmount(new BigDecimal("20.00"))
                .orderStatus(OrderStatus.SHIPPED)
                .paymentStatus(PaymentStatus.PAID)
                .shippingAddress("402, Skylark Residency, Indiranagar, Bengaluru 560038")
                .build();
        order2.getOrderItems().add(OrderItem.builder()
                .order(order2).product(keyboard).quantity(1).price(keyboard.getPrice()).subtotal(keyboard.getPrice()).build());
        orderRepository.save(order2);

        paymentRepository.save(Payment.builder()
                .order(order2)
                .amount(o2Total)
                .paymentMethod(PaymentMethod.CARD)
                .paymentStatus(PaymentStatus.PAID)
                .transactionId("TXN-441209834112")
                .build());

        // Order 3 for Priya: PENDING & PAID (so Admin dashboard shows pending + revenue)
        Product watch = products.get(8);
        Order order3 = Order.builder()
                .orderNumber("ORD-2026-10912")
                .user(priya)
                .totalAmount(watch.getPrice())
                .discountAmount(BigDecimal.ZERO)
                .orderStatus(OrderStatus.PENDING)
                .paymentStatus(PaymentStatus.PAID)
                .shippingAddress("18B, Park Street, Sector 14, Gurugram 122001")
                .build();
        order3.getOrderItems().add(OrderItem.builder()
                .order(order3).product(watch).quantity(1).price(watch.getPrice()).subtotal(watch.getPrice()).build());
        orderRepository.save(order3);

        paymentRepository.save(Payment.builder()
                .order(order3)
                .amount(watch.getPrice())
                .paymentMethod(PaymentMethod.CARD)
                .paymentStatus(PaymentStatus.PAID)
                .transactionId("TXN-773190248811")
                .build());

        // Seed Wishlist for Aarav
        wishlistRepository.saveAll(List.of(
                Wishlist.builder().user(aarav).product(products.get(4)).build(),
                Wishlist.builder().user(aarav).product(products.get(8)).build(),
                Wishlist.builder().user(aarav).product(products.get(11)).build()
        ));

        // Seed Notifications for Aarav
        notificationRepository.saveAll(List.of(
                Notification.builder()
                        .user(aarav)
                        .message("Your order ORD-2026-10421 has been delivered!")
                        .type(NotificationType.ORDER_DELIVERED)
                        .isRead(true)
                        .build(),
                Notification.builder()
                        .user(aarav)
                        .message("Payment of $" + o2Total + " received for order ORD-2026-10894.")
                        .type(NotificationType.PAYMENT_SUCCESS)
                        .isRead(false)
                        .build(),
                Notification.builder()
                        .user(aarav)
                        .message("Your order ORD-2026-10894 has been shipped and is on the way!")
                        .type(NotificationType.ORDER_SHIPPED)
                        .isRead(false)
                        .build()
        ));
    }
}
