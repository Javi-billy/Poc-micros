package com.example.demo.infrastructure.adapter.in.kafka;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.example.demo.avro.PedidoAvro;
import com.example.demo.domain.model.Pedido;
import com.example.demo.domain.port.in.ProcesarPedidoUseCase;

@Component
public class NotificacionConsumer {

	private static final String SAGA_RESPONSE_TOPIC = "order-saga-responses";

	@Value("${server.port}")
	private String puerto;

	private final ProcesarPedidoUseCase procesarPedidoUseCase;
	private final KafkaTemplate<String, Object> kafkaTemplate;

	public NotificacionConsumer(ProcesarPedidoUseCase procesarPedidoUseCase,
			KafkaTemplate<String, Object> kafkaTemplate) {
		this.procesarPedidoUseCase = procesarPedidoUseCase;
		this.kafkaTemplate = kafkaTemplate;
	}

	@RetryableTopic(attempts = "3", backOff = @BackOff(delay = 1000, multiplier = 2.0), dltStrategy = DltStrategy.FAIL_ON_ERROR)
	@KafkaListener(topics = "${kafka.topic.pedidos}", groupId = "${spring.kafka.consumer.group-id}")
	public void procesarPedido(PedidoAvro pedidoAvro, @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
			@Header(KafkaHeaders.OFFSET) long offset, Acknowledgment ack) {

		String pedidoIdStr = pedidoAvro.getId().toString();
		System.out.println("[Instancia puerto " + puerto + "] -> Partición: " + particion + " | Offset: " + offset
				+ " | Pedido: " + pedidoAvro.getId().toString());

		// 1. Mapeamos de Avro (infraestructura) a Pedido (dominio puro)
		Pedido pedido = new Pedido(pedidoAvro.getId().toString(), pedidoAvro.getProducto().toString(),
				pedidoAvro.getCantidad());

		try {
			// 2. Ejecutamos el caso de uso
			boolean procesadoConExito = procesarPedidoUseCase.procesar(pedido);

			// 3. Si tuvo éxito, confirmamos offset y notificamos CONFIRMED a la Saga
			UUID orderId = UUID.fromString(pedidoIdStr);
			if (procesadoConExito) {
				kafkaTemplate.send(SAGA_RESPONSE_TOPIC, pedidoIdStr,
						new OrderSagaResponseEvent(orderId, "CONFIRMED", "Stock descontado correctamente"));

				ack.acknowledge();
				System.out.println("COMMIT MANUAL -> Offset " + offset + " confirmado en Kafka.");
			} else {
				kafkaTemplate.send(SAGA_RESPONSE_TOPIC, pedidoIdStr,
						new OrderSagaResponseEvent(orderId, "CANCELLED", "Stock insuficiente para el producto"));
				ack.acknowledge();
				System.out.println("COMMIT MANUAL -> Offset " + offset + " rechazado por falta de stock (CANCELLED).");
			}
		} catch (Exception e) {
			System.err.println("Error al procesar pedido " + pedidoIdStr + ": " + e.getMessage());
			throw e;
		}
	}

	@DltHandler
	public void manejarErrorEnDlt(PedidoAvro pedido, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
			@Header(KafkaHeaders.EXCEPTION_MESSAGE) String errorMessage, Acknowledgment ack) {
		String pedidoIdStr = pedido.getId().toString();
		System.err.println("[Instancia puerto " + puerto + "] ALERTA DLT -> Pedido enviado a " + topic + ": "
				+ pedidoIdStr + " | Error final: " + errorMessage);

		// Compensación Saga: notificamos a ms-pedidos que cancele la orden
		UUID orderId = UUID.fromString(pedidoIdStr);
		kafkaTemplate.send(SAGA_RESPONSE_TOPIC, pedidoIdStr, new OrderSagaResponseEvent(orderId, "CANCELLED",
				"Fallo al descontar stock tras agotar reintentos: " + errorMessage));
		ack.acknowledge();
	}

	public record OrderSagaResponseEvent(UUID orderId, String status, // "CONFIRMED" o "CANCELLED"
			String reason) {
	}
}
