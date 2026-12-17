package com.example.demo.infrastructure.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.domain.model.Pedido;
import com.example.demo.infrastructure.adapter.out.kafka.PedidoCanceladoProducer;
import com.example.demo.infrastructure.adapter.out.kafka.PedidoProducer;
import com.fasterxml.jackson.databind.ObjectMapper;

class OutboxRelayTest {

	private OutboxRepository outboxRepository;
	private PedidoProducer pedidoProducer;
	private PedidoCanceladoProducer pedidoCanceladoProducer;
	private ObjectMapper objectMapper;
	private OutboxRelay outboxRelay;

	@BeforeEach
	void setUp() {
		outboxRepository = mock(OutboxRepository.class);
		pedidoProducer = mock(PedidoProducer.class);
		pedidoCanceladoProducer = mock(PedidoCanceladoProducer.class);
		objectMapper = new ObjectMapper(); // Usamos ObjectMapper real para validar la deserialización JSON

		outboxRelay = new OutboxRelay(outboxRepository, pedidoProducer, pedidoCanceladoProducer, objectMapper);
	}

	@Test
	void deberiaEnviarEventoCreatedYMarcarComoEnviado() {
		// Given
		OutboxEvent evento = new OutboxEvent();
		evento.setId(1L);
		evento.setType("CREATED");
		evento.setPayload("{\"id\":\"pedido-100\",\"producto\":\"PROD-100\",\"cantidad\":2}");
		evento.setEnviado(false);

		when(outboxRepository.findByEnviadoFalse()).thenReturn(List.of(evento));

		// When
		outboxRelay.publicarEventosPendientes();

		// Then
		Pedido pedidoEsperado = new Pedido("pedido-100", "PROD-100", 2);
		verify(pedidoProducer, times(1)).enviarPedido(pedidoEsperado);
		verify(pedidoCanceladoProducer, never()).enviarPedido(any());

		assertTrue(evento.isEnviado());
		verify(outboxRepository, times(1)).save(evento);
	}

	@Test
	void deberiaEnviarEventoCancelledYMarcarComoEnviado() {
		// Given
		OutboxEvent evento = new OutboxEvent();
		evento.setId(2L);
		evento.setType("CANCELLED");
		evento.setPayload("{\"id\":\"pedido-100\",\"producto\":\"PROD-100\",\"cantidad\":2}");
		evento.setEnviado(false);

		when(outboxRepository.findByEnviadoFalse()).thenReturn(List.of(evento));

		// When
		outboxRelay.publicarEventosPendientes();

		// Then
		Pedido pedidoEsperado = new Pedido("pedido-100", "PROD-100", 2);
		verify(pedidoCanceladoProducer, times(1)).enviarPedido(pedidoEsperado);
		verify(pedidoProducer, never()).enviarPedido(any());

		assertTrue(evento.isEnviado());
		verify(outboxRepository, times(1)).save(evento);
	}

	@Test
	void noDeberiaMarcarComoEnviadoSiFallaElEnvioAKafka() {
		// Given
		OutboxEvent evento = new OutboxEvent();
		evento.setId(3L);
		evento.setType("CREATED");
		evento.setPayload("{\"id\":\"pedido-100\",\"producto\":\"PROD-100\",\"cantidad\":2}");
		evento.setEnviado(false);

		when(outboxRepository.findByEnviadoFalse()).thenReturn(List.of(evento));
		doThrow(new RuntimeException("Broker Kafka no disponible")).when(pedidoProducer)
				.enviarPedido(any(Pedido.class));

		// When
		outboxRelay.publicarEventosPendientes();

		// Then: El evento sigue en false y no se guarda como enviado para reintentarlo
		// en 3 segundos
		assertFalse(evento.isEnviado());
		verify(outboxRepository, never()).save(any());
	}

	@Test
	void noDeberiaHacerNadaCuandoNoHayEventosPendientes() {
		// Given
		when(outboxRepository.findByEnviadoFalse()).thenReturn(List.of());

		// When
		outboxRelay.publicarEventosPendientes();

		// Then
		verify(pedidoProducer, never()).enviarPedido(any());
		verify(pedidoCanceladoProducer, never()).enviarPedido(any());
		verify(outboxRepository, never()).save(any());
	}
}
