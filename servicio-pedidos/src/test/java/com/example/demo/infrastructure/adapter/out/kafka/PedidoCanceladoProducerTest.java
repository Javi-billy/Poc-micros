package com.example.demo.infrastructure.adapter.out.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import com.example.demo.avro.PedidoCanceladoAvro;
import com.example.demo.domain.model.Pedido;

class PedidoCanceladoProducerTest {

	private KafkaTemplate<String, PedidoCanceladoAvro> kafkaTemplate;
	private PedidoCanceladoProducer producer;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		kafkaTemplate = mock(KafkaTemplate.class);
		producer = new PedidoCanceladoProducer(kafkaTemplate);
	}

	@Test
	void deberiaMapearPedidoAAvroYEnviarAlTopicoDeCancelados() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When
		producer.enviarPedido(pedido);

		// Then
		ArgumentCaptor<PedidoCanceladoAvro> avroCaptor = ArgumentCaptor.forClass(PedidoCanceladoAvro.class);
		verify(kafkaTemplate, times(1)).send(eq("pedidos-cancelados-avro-topic"), eq("pedido-100"),
				avroCaptor.capture());

		PedidoCanceladoAvro eventoEnviado = avroCaptor.getValue();
		assertEquals("pedido-100", eventoEnviado.getId().toString());
		assertEquals("PROD-100", eventoEnviado.getProducto().toString());
		assertEquals(3, eventoEnviado.getCantidad());
	}
}
