package com.example.demo.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.domain.model.Pedido;
import com.example.demo.domain.port.out.InventarioPort;

class ProcesarPedidoServiceTest {

	private InventarioPort inventarioPort;
	private ProcesarPedidoService procesarPedidoService;

	@BeforeEach
	void setUp() {
		inventarioPort = mock(InventarioPort.class);
		procesarPedidoService = new ProcesarPedidoService(inventarioPort);
	}

	@Test
	void deberiaDescontarStockYDevolverTrueCuandoEsPedidoNuevo() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When
		boolean resultado = procesarPedidoService.procesar(pedido);

		// Then
		assertTrue(resultado);
		verify(inventarioPort, times(1)).descontarStock("PROD-100", 3);
	}

	@Test
	void deberiaIgnorarDuplicadoPorIdempotenciaYDevolverTrueSinVolverADescontarStock() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When: Procesamos el mismo pedido dos veces seguidas
		boolean primerIntento = procesarPedidoService.procesar(pedido);
		boolean segundoIntento = procesarPedidoService.procesar(pedido);

		// Then: Ambos devuelven true (para hacer ack en Kafka), pero solo descuenta
		// stock 1 vez
		assertTrue(primerIntento);
		assertTrue(segundoIntento);
		verify(inventarioPort, times(1)).descontarStock("PROD-100", 3);
	}

	@Test
	void deberiaLanzarExcepcionCuandoIdEsFalloRedParaActivarReintentos() {
		// Given
		Pedido pedidoFallo = new Pedido("FALLO-RED", "PROD-100", 2);

		// When & Then
		RuntimeException ex = assertThrows(RuntimeException.class, () -> procesarPedidoService.procesar(pedidoFallo));

		assertEquals("Fallo de red simulado al conectar con inventario", ex.getMessage());
		verify(inventarioPort, never()).descontarStock(anyString(), anyInt());
	}
}
