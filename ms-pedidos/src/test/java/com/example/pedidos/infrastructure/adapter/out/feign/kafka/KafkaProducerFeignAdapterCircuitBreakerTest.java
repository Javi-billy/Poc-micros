package com.example.pedidos.infrastructure.adapter.out.feign.kafka;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.example.pedidos.domain.model.Order;
import com.example.pedidos.infrastructure.adapter.out.feign.ExternalServiceUnavailableException;

import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;

// Levantamos SOLO el adaptador y Resilience4j, sin BD ni Kafka
@SpringBootTest(classes = { KafkaProducerFeignAdapter.class, CircuitBreakerAutoConfiguration.class,
		AopAutoConfiguration.class })
@EnableAspectJAutoProxy
class KafkaProducerFeignAdapterCircuitBreakerTest {

	@Autowired
	private KafkaProducerFeignAdapter adapter;

	@MockitoBean
	private KafkaProducerFeignClient feignClient;

	@Test
	void deberiaActivarFallbackYLanzarExternalServiceUnavailableExceptionCuandoFallaFeign() {
		// Given
		Order order = new Order(UUID.randomUUID(), "PROD-100", 2, new BigDecimal("40.00"), "test@mail.com", "PENDING");
		doThrow(new RuntimeException("Connection refused")).when(feignClient).sendOrderEvent(any());

		// When & Then: Si la firma de fallbackPublishOrder es correcta, captura
		// RuntimeException
		// y la transforma en ExternalServiceUnavailableException
		assertThrows(ExternalServiceUnavailableException.class, () -> adapter.publishOrderCreated(order));
	}
}
