package com.example.pedidos.infrastructure.adapter.in.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.pedidos.domain.port.in.UpdateOrderStatusUseCase;
import com.example.pedidos.infrastructure.adapter.in.messaging.OrderSagaResponseListener.OrderSagaResponseEvent;

class OrderSagaResponseListenerTest {

	private UpdateOrderStatusUseCase updateOrderStatusUseCase;
	private OrderSagaResponseListener listener;

	@BeforeEach
	void setUp() {
		updateOrderStatusUseCase = mock(UpdateOrderStatusUseCase.class);
		listener = new OrderSagaResponseListener(updateOrderStatusUseCase);
	}

	@Test
	void deberiaConfirmarPedidoCuandoEventoEsConfirmed() {
		// Given
		UUID orderId = UUID.randomUUID();
		OrderSagaResponseEvent event = new OrderSagaResponseEvent(orderId, "CONFIRMED", "Stock descontado");

		// When
		listener.onSagaResponse(event);

		// Then
		verify(updateOrderStatusUseCase, times(1)).updateStatus(orderId, "CONFIRMED");
	}

	@Test
	void deberiaCancelarPedidoCuandoEventoEsCancelled() {
		// Given
		UUID orderId = UUID.randomUUID();
		OrderSagaResponseEvent event = new OrderSagaResponseEvent(orderId, "CANCELLED", "Sin stock");

		// When
		listener.onSagaResponse(event);

		// Then
		verify(updateOrderStatusUseCase, times(1)).updateStatus(orderId, "CANCELLED");
	}

	@Test
	void deberiaIgnorarEventoCuandoEstadoNoEsReconocido() {
		// Given
		UUID orderId = UUID.randomUUID();
		OrderSagaResponseEvent event = new OrderSagaResponseEvent(orderId, "OTRO_ESTADO", "Motivo");

		// When
		listener.onSagaResponse(event);

		// Then
		verify(updateOrderStatusUseCase, never()).updateStatus(any(), anyString());
	}
}
