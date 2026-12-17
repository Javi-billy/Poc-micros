package com.example.pedidos.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.pedidos.domain.model.Order;
import com.example.pedidos.domain.port.out.OrderRepositoryPort;

class UpdateOrderStatusServiceTest {

	private OrderRepositoryPort orderRepositoryPort;
	private UpdateOrderStatusService updateOrderStatusService;

	@BeforeEach
	void setUp() {
		orderRepositoryPort = mock(OrderRepositoryPort.class);
		updateOrderStatusService = new UpdateOrderStatusService(orderRepositoryPort);
	}

	@Test
	void shouldConfirmOrderAndSaveWhenNewStatusIsConfirmed() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order pendingOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "PENDING");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(pendingOrder));

		// When
		updateOrderStatusService.updateStatus(orderId, "CONFIRMED");

		// Then
		assertEquals("CONFIRMED", pendingOrder.getStatus());
		verify(orderRepositoryPort, times(1)).save(pendingOrder);
	}

	@Test
	void shouldCancelOrderAndSaveWhenNewStatusIsCancelled() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order pendingOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "PENDING");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(pendingOrder));

		// When
		updateOrderStatusService.updateStatus(orderId, "CANCELLED");

		// Then
		assertEquals("CANCELLED", pendingOrder.getStatus());
		verify(orderRepositoryPort, times(1)).save(pendingOrder);
	}

	@Test
	void shouldThrowExceptionAndNotSaveWhenOrderDoesNotExist() {
		// Given
		UUID orderId = UUID.randomUUID();
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.empty());

		// When & Then
		RuntimeException ex = assertThrows(RuntimeException.class,
				() -> updateOrderStatusService.updateStatus(orderId, "CONFIRMED"));

		assertTrue(ex.getMessage().contains(orderId.toString()));
		verify(orderRepositoryPort, never()).save(any());
	}

	@Test
	void shouldKeepPendingStatusWhenStatusIsUnrecognized() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order pendingOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "PENDING");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(pendingOrder));

		// When
		updateOrderStatusService.updateStatus(orderId, "ESTADO_INVALIDO");

		// Then
		assertEquals("PENDING", pendingOrder.getStatus());
		verify(orderRepositoryPort, times(1)).save(pendingOrder);
	}
}
