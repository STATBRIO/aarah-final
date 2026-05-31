package com.aarah.backend.discount.service;

import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.repository.DiscountCustomerUsageRepository;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.repository.OrderDiscountRedemptionRepository;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscountPerUserLimitServiceTest {

    @Mock
    private DiscountCustomerUsageRepository customerUsageRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DiscountRepository discountRepository;
    @Mock
    private OrderDiscountRedemptionRepository redemptionRepository;

    private DiscountPerUserLimitService service;

    private Discount welcomeCoupon;
    private User user;

    @BeforeEach
    void setUp() {
        service = new DiscountPerUserLimitService(
                customerUsageRepository,
                orderRepository,
                discountRepository,
                redemptionRepository);

        welcomeCoupon = new Discount();
        welcomeCoupon.setCode("INVITE25");
        welcomeCoupon.setOncePerCustomer(false);
        welcomeCoupon.setPerUserLimit(null);
        ReflectionTestUtils.setField(welcomeCoupon, "id", 10L);

        user = new User();
        ReflectionTestUtils.setField(user, "id", 42L);
    }

    @Test
    void effectivePerUserLimit_defaultsToOneForAllCoupons() {
        assertEquals(1, service.effectivePerUserLimit(welcomeCoupon));
    }

    @Test
    void hasCustomerReachedLimit_blocksWhenPaidOrderExists() {
        when(customerUsageRepository.countByDiscount_IdAndUser_Id(10L, 42L)).thenReturn(0L);
        when(orderRepository.countNonCancelledDiscountUses(42L, 10L)).thenReturn(1L);
        when(redemptionRepository.countActiveByUserIdAndDiscountId(42L, 10L)).thenReturn(0L);

        assertTrue(service.hasCustomerReachedLimit(welcomeCoupon, 42L));
    }

    @Test
    void hasCustomerReachedLimit_blocksWhenActiveRedemptionExists() {
        when(customerUsageRepository.countByDiscount_IdAndUser_Id(10L, 42L)).thenReturn(0L);
        when(orderRepository.countNonCancelledDiscountUses(42L, 10L)).thenReturn(0L);
        when(redemptionRepository.countActiveByUserIdAndDiscountId(42L, 10L)).thenReturn(1L);

        assertTrue(service.hasCustomerReachedLimit(welcomeCoupon, 42L));
    }

    @Test
    void hasCustomerReachedLimit_allowsDifferentUser() {
        when(customerUsageRepository.countByDiscount_IdAndUser_Id(10L, 99L)).thenReturn(0L);
        when(orderRepository.countNonCancelledDiscountUses(99L, 10L)).thenReturn(0L);
        when(redemptionRepository.countActiveByUserIdAndDiscountId(99L, 10L)).thenReturn(0L);

        assertFalse(service.hasCustomerReachedLimit(welcomeCoupon, 99L));
    }

    @Test
    void reserveCustomerUsage_rejectsSecondAttemptForSameUser() {
        when(customerUsageRepository.countByDiscount_IdAndUser_Id(10L, 42L)).thenReturn(1L);
        when(orderRepository.countNonCancelledDiscountUses(42L, 10L)).thenReturn(1L);
        when(redemptionRepository.countActiveByUserIdAndDiscountId(42L, 10L)).thenReturn(0L);

        assertThrows(BadRequestException.class, () -> service.reserveCustomerUsage(welcomeCoupon, user));
        verify(customerUsageRepository, never()).save(any());
    }

    @Test
    void reserveCustomerUsage_isIdempotentWhenReservationAlreadyExists() {
        when(customerUsageRepository.countByDiscount_IdAndUser_Id(10L, 42L)).thenReturn(0L);
        when(orderRepository.countNonCancelledDiscountUses(42L, 10L)).thenReturn(0L);
        when(redemptionRepository.countActiveByUserIdAndDiscountId(42L, 10L)).thenReturn(0L);
        when(customerUsageRepository.existsByDiscount_IdAndUser_Id(10L, 42L)).thenReturn(true);

        service.reserveCustomerUsage(welcomeCoupon, user);

        verify(customerUsageRepository, never()).save(any());
    }

    @Test
    void hasCustomerReachedLimit_excludesCurrentOrderDuringPaymentConfirmation() {
        when(orderRepository.countNonCancelledDiscountUsesExcludingOrder(42L, 10L, 500L)).thenReturn(0L);
        when(redemptionRepository.countActiveByUserIdAndDiscountIdExcludingOrder(42L, 10L, 500L)).thenReturn(0L);

        assertFalse(service.hasCustomerReachedLimit(welcomeCoupon, 42L, 500L));
    }
}
