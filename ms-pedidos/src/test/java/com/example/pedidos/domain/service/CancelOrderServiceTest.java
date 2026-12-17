package com.example.pedidos.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.pedidos.domain.exception.OrderNotFoundException;
import com.example.pedidos.domain.model.Order;
import com.example.pedidos.domain.port.out.EventPublisherPort;
import com.example.pedidos.domain.port.out.OrderRepositoryPort;

public class CancelOrderServiceTest {

	private OrderRepositoryPort orderRepositoryPort;
	private EventPublisherPort eventPublisherPort;
	private CancelOrderService cancelOrderService;

	@BeforeEach
	void setUp() {
		orderRepositoryPort = mock(OrderRepositoryPort.class);
		eventPublisherPort = mock(EventPublisherPort.class);

		cancelOrderService = new CancelOrderService(orderRepositoryPort, eventPublisherPort);
	}

	@Test
	void shouldCancelOrderAndPublishEventWhenOrderExists() {
		// Given (Preparación)
		UUID orderId = UUID.randomUUID();
		Order existingOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("99.98"), "cliente@test.com",
				"CONFIRMED");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(existingOrder));
		when(orderRepositoryPort.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// When
		Order result = cancelOrderService.cancelOrder(orderId);

		// Then
		assertEquals("CANCELLED", result.getStatus());
		verify(orderRepositoryPort, times(1)).save(existingOrder);
		verify(eventPublisherPort, times(1)).publishOrderCancelled(result);
	}

	@Test
	void shouldThrowOrderNotFoundExceptionWhenOrderDoesNotExist() {
		// Given
		UUID orderId = UUID.randomUUID();
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.empty());

		// When & Then
		assertThrows(OrderNotFoundException.class, () -> cancelOrderService.cancelOrder(orderId));

		verify(orderRepositoryPort, never()).save(any());
		verify(eventPublisherPort, never()).publishOrderCancelled(any());
	}

	@Test
	void shouldNotSaveOrPublishWhenOrderIsAlreadyCancelled() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order alreadyCancelledOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("99.98"), "cliente@test.com",
				"CANCELLED");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(alreadyCancelledOrder));

		// When & Then (asumiendo que order.cancel() lanza excepción si ya está
		// CANCELLED)
		assertThrows(RuntimeException.class, () -> cancelOrderService.cancelOrder(orderId));

		verify(orderRepositoryPort, never()).save(any());
		verify(eventPublisherPort, never()).publishOrderCancelled(any());
	}

	@Test
	void shouldRevertToPreviousStatusWhenPublishingCancelledEventFails() {
		// Given
		UUID orderId = UUID.randomUUID();
		Order confirmedOrder = new Order(orderId, "PROD-100", 2, new BigDecimal("99.98"), "cliente@test.com",
				"CONFIRMED");
		when(orderRepositoryPort.findById(orderId)).thenReturn(Optional.of(confirmedOrder));
		when(orderRepositoryPort.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		doThrow(new RuntimeException("servicio-pedidos no disponible")).when(eventPublisherPort)
				.publishOrderCancelled(any(Order.class));

		// When & Then
		assertThrows(RuntimeException.class, () -> cancelOrderService.cancelOrder(orderId));

		// Verificamos que primero guardó CANCELLED y tras el fallo revirtió a CONFIRMED
		ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
		verify(orderRepositoryPort, times(2)).save(orderCaptor.capture());

		List<Order> savedOrders = orderCaptor.getAllValues();
		assertEquals("CANCELLED", savedOrders.get(0).getStatus());
		assertEquals("CONFIRMED", savedOrders.get(1).getStatus());
	}
}
