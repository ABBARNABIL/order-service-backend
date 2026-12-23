package com.contoso.demo.orderservice.service;

import com.contoso.demo.orderservice.model.Order;
import com.contoso.demo.orderservice.model.OrderStatus;
import com.contoso.demo.orderservice.repository.OrderRepository;
import com.contoso.demo.orderservice.service.OrderService.DeleteResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceUnitTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void totalForCustomerReturnsZeroWhenNoOrders() {
        when(orderRepository.findByCustomer("nobody")).thenReturn(Collections.emptyList());

        assertEquals(BigDecimal.ZERO, orderService.totalForCustomer("nobody"));
    }

    @Test
    void totalForCustomerSumsAllAmounts() {
        when(orderRepository.findByCustomer("alice")).thenReturn(Arrays.asList(
                new Order("alice", new BigDecimal("120.50")),
                new Order("alice", new BigDecimal("80.00"))
        ));

        assertEquals(new BigDecimal("200.50"), orderService.totalForCustomer("alice"));
    }

    @Test
    void findByIdDelegatesToRepository() {
        Order order = new Order("bob", new BigDecimal("42.99"));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Optional<Order> result = orderService.findById(1L);

        assertTrue(result.isPresent());
        assertEquals("bob", result.get().getCustomer());
    }

    @Test
    void createPersistsOrder() {
        Order order = new Order("carol", new BigDecimal("10.00"));
        order.setStatus(OrderStatus.COMPLETED);
        when(orderRepository.save(order)).thenReturn(order);

        orderService.create(order);

        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void updateStatusPersistsTheRequestedStatus() {
        Order order = new Order("dave", new BigDecimal("15.00"));
        when(orderRepository.findById(4L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Optional<Order> result = orderService.updateStatus(4L, OrderStatus.PROCESSING);

        assertTrue(result.isPresent());
        assertEquals(OrderStatus.PROCESSING, result.get().getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void updateStatusReturnsEmptyWhenOrderIsMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Order> result = orderService.updateStatus(99L, OrderStatus.COMPLETED);

        assertFalse(result.isPresent());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void deleteRemovesPendingOrder() {
        Order order = new Order("dave", new BigDecimal("15.00"));
        when(orderRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(order));

        assertEquals(DeleteResult.DELETED, orderService.delete(4L));
        verify(orderRepository).delete(order);
    }

    @Test
    void deleteReturnsNotFoundWhenOrderIsMissing() {
        when(orderRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertEquals(DeleteResult.NOT_FOUND, orderService.delete(99L));
        verify(orderRepository, never()).delete(any(Order.class));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void deleteRejectsNonPendingOrder(OrderStatus status) {
        Order order = new Order("dave", new BigDecimal("15.00"));
        order.setStatus(status);
        when(orderRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(order));

        assertEquals(DeleteResult.NOT_PENDING, orderService.delete(4L));
        verify(orderRepository, never()).delete(any(Order.class));
    }
}
