package com.shopsphere.config;

import com.shopsphere.entity.*;
import com.shopsphere.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(RoleRepository roleRepository,
                      UserRepository userRepository,
                      CategoryRepository categoryRepository,
                      ProductRepository productRepository,
                      CouponRepository couponRepository,
                      PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_ADMIN")));
        Role customerRole = roleRepository.findByName("ROLE_CUSTOMER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_CUSTOMER")));
        roleRepository.findByName("ROLE_SELLER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_SELLER")));

        if (!userRepository.existsByEmail("admin@shopsphere.com")) {
            User admin = new User();
            admin.setFullName("ShopSphere Admin");
            admin.setEmail("admin@shopsphere.com");
            admin.setPassword(passwordEncoder.encode("Admin@123"));
            admin.setPhone("9876543210");
            admin.setRoles(Set.of(adminRole, customerRole));
            userRepository.save(admin);
        }

        if (!userRepository.existsByEmail("customer@shopsphere.com")) {
            User customer = new User();
            customer.setFullName("Demo Customer");
            customer.setEmail("customer@shopsphere.com");
            customer.setPassword(passwordEncoder.encode("Customer@123"));
            customer.setPhone("9123456789");
            customer.setRoles(Set.of(customerRole));
            userRepository.save(customer);
        }

        if (categoryRepository.count() == 0) {
            Category electronics = createCategory("Electronics", "electronics", "Laptops, smartphones, headphones, and gadgets");
            Category fashion = createCategory("Fashion", "fashion", "Apparel, footwear, and lifestyle accessories");
            Category home = createCategory("Home & Kitchen", "home-kitchen", "Smart appliances and home essentials");
            Category audio = createCategory("Audio & Wearables", "audio-wearables", "Wireless earbuds, speakers, and smartwatches");

            seedProduct("AeroBook Pro 15 Laptop", "aerobook-pro-15", "TechNova",
                    "15.6-inch Full HD IPS laptop with 16GB RAM, 512GB NVMe SSD, backlit keyboard, and 12-hour battery life.",
                    new BigDecimal("64999.00"), new BigDecimal("58999.00"), "SKU-LAP-101", electronics, 18,
                    List.of("https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=800",
                            "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800"));

            seedProduct("PulseX 5G Smartphone", "pulsex-5g-phone", "VoltMobile",
                    "6.7-inch AMOLED 120Hz display, 50MP OIS camera, 5000mAh battery with 67W turbo charging.",
                    new BigDecimal("29999.00"), new BigDecimal("25999.00"), "SKU-PHN-102", electronics, 32,
                    List.of("https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800",
                            "https://images.unsplash.com/photo-1592899677977-9c10ca588bbd?w=800"));

            seedProduct("SonicWave ANC Headphones", "sonicwave-anc-headphones", "AudioCraft",
                    "Active Noise Cancelling wireless over-ear headphones with 40 hours playtime and spatial audio.",
                    new BigDecimal("7999.00"), new BigDecimal("5999.00"), "SKU-AUD-201", audio, 45,
                    List.of("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=800",
                            "https://images.unsplash.com/photo-1583394838336-acd977736f90?w=800"));

            seedProduct("ChronoFit Smartwatch S4", "chronofit-smartwatch-s4", "AudioCraft",
                    "GPS fitness tracker, AMOLED always-on screen, SpO2 monitoring, and 5ATM water resistance.",
                    new BigDecimal("8499.00"), new BigDecimal("6999.00"), "SKU-WAT-202", audio, 4,
                    List.of("https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=800"));

            seedProduct("UrbanStride Running Sneakers", "urbanstride-sneakers", "StrideCo",
                    "Lightweight breathable knit running shoes with responsive foam cushioning for everyday comfort.",
                    new BigDecimal("4499.00"), new BigDecimal("3299.00"), "SKU-FSH-301", fashion, 50,
                    List.of("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800"));

            seedProduct("Classic Denim Utility Jacket", "classic-denim-jacket", "UrbanMuse",
                    "100% cotton mid-wash structured denim jacket tailored for year-round layering.",
                    new BigDecimal("3499.00"), new BigDecimal("2799.00"), "SKU-FSH-302", fashion, 24,
                    List.of("https://images.unsplash.com/photo-1551028719-00167b16eac5?w=800"));

            seedProduct("BrewMaster Espresso Machine", "brewmaster-espresso", "HomeCraft",
                    "15-bar pressure stainless steel espresso maker with milk frother wand for cafe-grade coffee at home.",
                    new BigDecimal("14999.00"), new BigDecimal("12499.00"), "SKU-HOM-401", home, 12,
                    List.of("https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?w=800"));

            seedProduct("AirPure HEPA Smart Purifier", "airpure-hepa-purifier", "HomeCraft",
                    "True H13 HEPA filtration covering up to 500 sq ft with whisper-quiet sleep mode and AQI indicator.",
                    new BigDecimal("11999.00"), new BigDecimal("9999.00"), "SKU-HOM-402", home, 3,
                    List.of("https://images.unsplash.com/photo-1585771724684-38269d6639fd?w=800"));
        }

        if (couponRepository.count() == 0) {
            Coupon welcome = new Coupon();
            welcome.setCode("WELCOME10");
            welcome.setDiscountType("PERCENTAGE");
            welcome.setDiscountValue(new BigDecimal("10"));
            welcome.setMinOrderAmount(new BigDecimal("1000"));
            welcome.setMaxDiscount(new BigDecimal("2500"));
            welcome.setExpiryDate(LocalDateTime.now().plusYears(1));
            welcome.setUsageLimit(500);
            couponRepository.save(welcome);

            Coupon flat500 = new Coupon();
            flat500.setCode("SAVE500");
            flat500.setDiscountType("FIXED");
            flat500.setDiscountValue(new BigDecimal("500"));
            flat500.setMinOrderAmount(new BigDecimal("2500"));
            flat500.setExpiryDate(LocalDateTime.now().plusYears(1));
            flat500.setUsageLimit(300);
            couponRepository.save(flat500);
        }
    }

    private Category createCategory(String name, String slug, String desc) {
        Category cat = new Category();
        cat.setName(name);
        cat.setSlug(slug);
        cat.setDescription(desc);
        return categoryRepository.save(cat);
    }

    private void seedProduct(String name, String slug, String brand, String desc,
                             BigDecimal price, BigDecimal discountPrice, String sku,
                             Category category, int stock, List<String> urls) {
        Product p = new Product();
        p.setName(name);
        p.setSlug(slug);
        p.setBrand(brand);
        p.setDescription(desc);
        p.setPrice(price);
        p.setDiscountPrice(discountPrice);
        p.setSku(sku);
        p.setCategory(category);
        p.setAverageRating(4.5);
        p.setReviewCount(12);

        Inventory inv = new Inventory();
        inv.setProduct(p);
        inv.setStockQuantity(stock);
        inv.setLowStockThreshold(5);
        p.setInventory(inv);

        for (int i = 0; i < urls.size(); i++) {
            p.getImages().add(new ProductImage(p, urls.get(i), i == 0));
        }
        productRepository.save(p);
    }
}
