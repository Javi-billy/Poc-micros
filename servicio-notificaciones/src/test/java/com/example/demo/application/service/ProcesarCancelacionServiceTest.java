package com.example.demo.application.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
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

class ProcesarCancelacionServiceTest {

	private InventarioPort inventarioPort;
	private ProcesarCancelacionService procesarCancelacionService;

	@BeforeEach
	void setUp() {
		inventarioPort = mock(InventarioPort.class);
		procesarCancelacionService = new ProcesarCancelacionService(inventarioPort);
	}

	@Test
	void deberiaIncrementarStockYDevolverTrueCuandoEsCancelacionNueva() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When
		boolean resultado = procesarCancelacionService.procesarCancelacion(pedido);

		// Then
		assertTrue(resultado);
		verify(inventarioPort, times(1)).incrementarStock("PROD-100", 3);
	}

	@Test
	void deberiaIgnorarDuplicadoPorIdempotenciaYDevolverTrueSinVolverAIncrementarStock() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 3);

		// When: Procesamos la misma cancelación dos veces seguidas
		boolean primerIntento = procesarCancelacionService.procesarCancelacion(pedido);
		boolean segundoIntento = procesarCancelacionService.procesarCancelacion(pedido);

		// Then: Ambos devuelven true para hacer ack, pero solo repone stock 1 vez
		assertTrue(primerIntento);
		assertTrue(segundoIntento);
		verify(inventarioPort, times(1)).incrementarStock("PROD-100", 3);
	}

	@Test
	void deberiaDevolverFalseCuandoIdEsFalloRed() {
		// Given
		Pedido pedidoFallo = new Pedido("FALLO-RED", "PROD-100", 2);

		// When
		boolean resultado = procesarCancelacionService.procesarCancelacion(pedidoFallo);

		// Then
		assertFalse(resultado);
		verify(inventarioPort, never()).incrementarStock(anyString(), anyInt());
	}
}
