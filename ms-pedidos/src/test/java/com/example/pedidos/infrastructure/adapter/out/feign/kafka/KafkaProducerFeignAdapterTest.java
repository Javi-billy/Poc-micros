package com.example.pedidos.infrastructure.adapter.out.feign.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.pedidos.domain.model.Order;
import com.example.pedidos.infrastructure.adapter.out.feign.kafka.KafkaProducerFeignClient.PedidoAvroRequest;

class KafkaProducerFeignAdapterTest {

	private KafkaProducerFeignClient feignClient;
	private KafkaProducerFeignAdapter adapter;

	@BeforeEach
	void setUp() {
		feignClient = mock(KafkaProducerFeignClient.class);
		adapter = new KafkaProducerFeignAdapter(feignClient);
	}

	@Test
	void deberiaMapearOrderYEnviarEventoCreacion() {
		// Given
		UUID id = UUID.randomUUID();
		Order order = new Order(id, "PROD-100", 3, new BigDecimal("60.00"), "test@mail.com", "PENDING");

		// When
		adapter.publishOrderCreated(order);

		// Then
		ArgumentCaptor<PedidoAvroRequest> captor = ArgumentCaptor.forClass(PedidoAvroRequest.class);
		verify(feignClient, times(1)).sendOrderEvent(captor.capture());

		PedidoAvroRequest enviado = captor.getValue();
		assertEquals(id.toString(), enviado.id()); // Ajusta si usas getters en lugar de record
		assertEquals("PROD-100", enviado.producto());
		assertEquals(3, enviado.cantidad());
	}
}
