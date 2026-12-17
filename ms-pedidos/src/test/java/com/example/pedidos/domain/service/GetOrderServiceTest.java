package com.example.pedidos.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.pedidos.domain.model.Order;
import com.example.pedidos.domain.port.out.OrderRepositoryPort;

class GetOrderServiceTest {

	private OrderRepositoryPort orderRepositoryPort;
	private GetOrderService getOrderService;

	@BeforeEach
	void setUp() {
		orderRepositoryPort = mock(OrderRepositoryPort.class);
		getOrderService = new GetOrderService(orderRepositoryPort);
	}

	@Test
	void shouldReturnOrderWhenIdExists() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order expectedOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com",
				"CONFIRMED");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(expectedOrder));

		// When
		Order result = getOrderService.getOrderById(orderId);

		// Then
		assertNotNull(result);
		assertEquals(orderId, result.getId());
		assertEquals("PROD-100", result.getProductCode());
		verify(orderRepositoryPort, times(1)).findById(orderId);
	}

	@Test
	void shouldThrowExceptionWhenOrderIdDoesNotExist() {
		// Given
		UUID orderId = UUID.randomUUID();
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.empty());

		// When & Then
		RuntimeException ex = assertThrows(RuntimeException.class, () -> getOrderService.getOrderById(orderId));
		assertTrue(ex.getMessage().contains(orderId.toString()));
		verify(orderRepositoryPort, times(1)).findById(orderId);
	}

	@Test
	void shouldReturnListOfOrdersWhenOrdersExist() {
		// Given
		Order order1 = new Order(UUID.randomUUID(), "PROD-100", 1, new BigDecimal("25.00"), "a@test.com", "CONFIRMED");
		Order order2 = new Order(UUID.randomUUID(), "PROD-200", 3, new BigDecimal("75.00"), "b@test.com", "PENDING");
		when(orderRepositoryPort.list()).thenReturn(List.of(Optional.of(order1), Optional.of(order2)));

		// When
		List<Order> result = getOrderService.getOrders();

		// Then
		assertEquals(2, result.size());
		assertEquals("PROD-100", result.get(0).getProductCode());
		assertEquals("PROD-200", result.get(1).getProductCode());
		verify(orderRepositoryPort, times(1)).list();
	}

	@Test
	void shouldReturnEmptyListWhenNoOrdersExist() {
		// Given
		when(orderRepositoryPort.list()).thenReturn(List.of());

		// When
		List<Order> result = getOrderService.getOrders();

		// Then
		assertTrue(result.isEmpty());
		verify(orderRepositoryPort, times(1)).list();
	}

	@Test
	void shouldThrowExceptionWhenListContainsEmptyOptional() {
		// Given
		Order order1 = new Order(UUID.randomUUID(), "PROD-100", 1, new BigDecimal("25.00"), "a@test.com", "CONFIRMED");
		when(orderRepositoryPort.list()).thenReturn(List.of(Optional.of(order1), Optional.empty()));

		// When & Then
		assertThrows(RuntimeException.class, () -> getOrderService.getOrders());
		verify(orderRepositoryPort, times(1)).list();
	}
}
