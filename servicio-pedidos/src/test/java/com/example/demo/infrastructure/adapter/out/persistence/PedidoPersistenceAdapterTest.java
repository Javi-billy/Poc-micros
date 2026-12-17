package com.example.demo.infrastructure.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.demo.domain.model.Pedido;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

class PedidoPersistenceAdapterTest {

	private OutboxRepository outboxRepository;
	private ObjectMapper objectMapper;
	private PedidoPersistenceAdapter adapter;

	@BeforeEach
	void setUp() {
		outboxRepository = mock(OutboxRepository.class);
		objectMapper = new ObjectMapper(); // Usamos ObjectMapper real para validar la serialización JSON
		adapter = new PedidoPersistenceAdapter(outboxRepository, objectMapper);
	}

	@Test
	void deberiaSerializarPedidoYGuardarOutboxEventCorrectamente() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When
		adapter.guardar(pedido, "CREATED");

		// Then
		ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
		verify(outboxRepository, times(1)).save(captor.capture());

		OutboxEvent guardado = captor.getValue();
		assertEquals("pedido-100", guardado.getAggregateId());
		assertEquals("CREATED", guardado.getType());
		assertFalse(guardado.isEnviado()); // Debe nacer como false para que lo recoja el OutboxRelay
		assertTrue(guardado.getPayload().contains("\"id\":\"pedido-100\""));
		assertTrue(guardado.getPayload().contains("\"producto\":\"PROD-100\""));
		assertTrue(guardado.getPayload().contains("\"cantidad\":3"));
	}

	@Test
	void deberiaLanzarRuntimeExceptionSiFallaLaSerializacionJson() throws Exception {
		// Given: Mockeamos ObjectMapper solo en este test para forzar el
		// JsonProcessingException
		ObjectMapper mockMapper = mock(ObjectMapper.class);
		PedidoPersistenceAdapter adapterConMock = new PedidoPersistenceAdapter(outboxRepository, mockMapper);

		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);
		when(mockMapper.writeValueAsString(pedido)).thenThrow(new JsonProcessingException("Error de formato") {
		});

		// When & Then
		assertThrows(RuntimeException.class, () -> adapterConMock.guardar(pedido, "CREATED"));
		verify(outboxRepository, never()).save(any());
	}
}
