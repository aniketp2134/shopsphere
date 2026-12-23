package com.shopsphere;

import com.shopsphere.entity.Coupon;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.repository.*;
import com.shopsphere.service.AuditService;
import com.shopsphere.service.CartService;
import com.shopsphere.service.NotificationService;
import com.shopsphere.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private CartService cartService;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private UserRepository userRepository;
    @Mock private ReturnRequestRepository returnRequestRepository;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void calculatePercentageDiscountShouldRespectMaxCap() {
        Coupon coupon = new Coupon();
        coupon.setCode("WELCOME10");
        coupon.setDiscountType("PERCENTAGE");
        coupon.setDiscountValue(new BigDecimal("10"));
        coupon.setMaxDiscount(new BigDecimal("2500"));

        BigDecimal discount = orderService.calculateDiscount(coupon, new BigDecimal("50000.00"));
        assertEquals(new BigDecimal("2500"), discount);
    }

    @Test
    void validateCouponShouldRejectInvalidCode() {
        when(couponRepository.findByCodeIgnoreCase("FAKE")).thenReturn(Optional.empty());
        assertThrows(BadRequestException.class, () -> orderService.validateCoupon("FAKE", new BigDecimal("2000")));
    }

    @Test
    void validateCouponShouldRejectExpiredCoupon() {
        Coupon expired = new Coupon();
        expired.setCode("OLD10");
        expired.setActive(true);
        expired.setExpiryDate(LocalDateTime.now().minusDays(1));
        expired.setUsageLimit(100);
        expired.setUsedCount(0);
        expired.setMinOrderAmount(BigDecimal.ZERO);

        when(couponRepository.findByCodeIgnoreCase("OLD10")).thenReturn(Optional.of(expired));
        assertThrows(BadRequestException.class, () -> orderService.validateCoupon("OLD10", new BigDecimal("2000")));
    }
}
