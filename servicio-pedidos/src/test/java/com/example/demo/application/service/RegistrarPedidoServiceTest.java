package com.example.demo.application.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.domain.model.Pedido;
import com.example.demo.domain.port.out.PedidoRepositoryPort;

class RegistrarPedidoServiceTest {

	private PedidoRepositoryPort pedidoRepositoryPort;
	private RegistrarPedidoService registrarPedidoService;

	@BeforeEach
	void setUp() {
		pedidoRepositoryPort = mock(PedidoRepositoryPort.class);
		registrarPedidoService = new RegistrarPedidoService(pedidoRepositoryPort);
	}

	@Test
	void deberiaGuardarEventoCreatedEnElRepositorioOutbox() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 2);

		// When
		registrarPedidoService.registrarPedido(pedido, "CREATED");

		// Then
		verify(pedidoRepositoryPort, times(1)).guardar(pedido, "CREATED");
	}

	@Test
	void deberiaGuardarEventoCancelledEnElRepositorioOutbox() {
		// Given
		Pedido pedido = new Pedido("pedido-100", "PROD-100", 2);

		// When
		registrarPedidoService.registrarPedido(pedido, "CANCELLED");

		// Then
		verify(pedidoRepositoryPort, times(1)).guardar(pedido, "CANCELLED");
	}
}
