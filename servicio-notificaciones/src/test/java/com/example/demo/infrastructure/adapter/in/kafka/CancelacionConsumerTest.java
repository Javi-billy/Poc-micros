package com.example.demo.infrastructure.adapter.in.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.avro.PedidoCanceladoAvro;
import com.example.demo.domain.model.Pedido;
import com.example.demo.domain.port.in.ProcesarCancelacionUseCase;

class CancelacionConsumerTest {

	private ProcesarCancelacionUseCase procesarCancelacionUseCase;
	private Acknowledgment ack;
	private CancelacionConsumer consumer;

	@BeforeEach
	void setUp() {
		procesarCancelacionUseCase = mock(ProcesarCancelacionUseCase.class);
		ack = mock(Acknowledgment.class);
		consumer = new CancelacionConsumer(procesarCancelacionUseCase);

		// Inyectamos el valor de @Value("${server.port}") sin levantar Spring
		ReflectionTestUtils.setField(consumer, "puerto", "8082");
	}

	@Test
	void deberiaMapearAvroProcesarCancelacionYConfirmarAckCuandoHayExito() {
		// Given
		PedidoCanceladoAvro avro = new PedidoCanceladoAvro("pedido-123", "PROD-100", 3);
		when(procesarCancelacionUseCase.procesarCancelacion(any(Pedido.class))).thenReturn(true);

		// When
		consumer.procesarCancelacion(avro, 0, 15L, ack);

		// Then
		ArgumentCaptor<Pedido> dtoCaptor = ArgumentCaptor.forClass(Pedido.class);
		verify(procesarCancelacionUseCase, times(1)).procesarCancelacion(dtoCaptor.capture());

		Pedido dtoEnviado = dtoCaptor.getValue();
		assertEquals("pedido-123", dtoEnviado.id());
		assertEquals("PROD-100", dtoEnviado.producto());
		assertEquals(3, dtoEnviado.cantidad());

		// Verificamos que se hizo commit manual del offset
		verify(ack, times(1)).acknowledge();
	}

	@Test
	void noDeberiaConfirmarAckCuandoProcesamientoDevuelveFalse() {
		// Given
		PedidoCanceladoAvro avro = new PedidoCanceladoAvro("pedido-123", "PROD-100", 3);
		when(procesarCancelacionUseCase.procesarCancelacion(any(Pedido.class))).thenReturn(false);

		// When
		consumer.procesarCancelacion(avro, 0, 15L, ack);

		// Then
		verify(ack, never()).acknowledge();
	}

	@Test
	void deberiaPropagarExcepcionParaActivarRetryableTopicCuandoFallaElCasoDeUso() {
		// Given
		PedidoCanceladoAvro avro = new PedidoCanceladoAvro("pedido-123", "PROD-100", 3);
		when(procesarCancelacionUseCase.procesarCancelacion(any(Pedido.class)))
				.thenThrow(new RuntimeException("Error conectando con ms-inventario"));

		// When & Then
		assertThrows(RuntimeException.class, () -> consumer.procesarCancelacion(avro, 0, 15L, ack));
		verify(ack, never()).acknowledge();
	}

	@Test
	void deberiaEjecutarManejadorDltSinLanzarErrores() {
		// Given
		PedidoCanceladoAvro avro = new PedidoCanceladoAvro("pedido-123", "PROD-100", 3);

		// When & Then (verificamos que el método DLT procesa la alerta sin fallar)
		consumer.manejarErrorEnDlt(avro, "pedidos-cancelados-avro-topic-dlt");
	}
}
