package com.example.demo.infrastructure.adapter.in.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.demo.domain.model.Pedido;
import com.example.demo.domain.port.in.RegistrarPedidoUseCase;

class PedidosControllerTest {

	private MockMvc mockMvc;
	private RegistrarPedidoUseCase registrarPedidoUseCase;

	@BeforeEach
	void setUp() {
		registrarPedidoUseCase = mock(RegistrarPedidoUseCase.class);
		PedidosController controller = new PedidosController(registrarPedidoUseCase);
		mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	@Test
	void deberiaRegistrarCreacionDePedidoYDevolver201Created() throws Exception {
		// Given
		String jsonRequest = """
				{
				    "id": "pedido-100",
				    "producto": "PROD-100",
				    "cantidad": 2
				}
				""";

		// When & Then
		mockMvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(jsonRequest))
				.andExpect(status().isCreated())
				.andExpect(content().string("Creacion Pedido registrado en BD de forma segura: pedido-100"));

		Pedido pedidoEsperado = new Pedido("pedido-100", "PROD-100", 2);
		verify(registrarPedidoUseCase, times(1)).registrarPedido(pedidoEsperado, "CREATED");
	}

	@Test
	void deberiaRegistrarCancelacionDePedidoYDevolver201Created() throws Exception {
		// Given
		String jsonRequest = """
				{
				    "id": "pedido-100",
				    "producto": "PROD-100",
				    "cantidad": 2
				}
				""";

		// When & Then
		mockMvc.perform(put("/pedidos/cancelacion").contentType(MediaType.APPLICATION_JSON).content(jsonRequest))
				.andExpect(status().isCreated())
				.andExpect(content().string("Cancelacion Pedido registrado en BD de forma segura: pedido-100"));

		Pedido pedidoEsperado = new Pedido("pedido-100", "PROD-100", 2);
		verify(registrarPedidoUseCase, times(1)).registrarPedido(pedidoEsperado, "CANCELLED");
	}
}
