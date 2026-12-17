package com.example.pedidos.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.pedidos.domain.model.CreateOrderCommand;
import com.example.pedidos.domain.model.Order;
import com.example.pedidos.domain.port.in.CancelOrderUseCase;
import com.example.pedidos.domain.port.in.CreateOrderUseCase;
import com.example.pedidos.domain.port.in.GetOrderUseCase;

class OrderControllerTest {

	private MockMvc mockMvc;
	private CreateOrderUseCase createOrderUseCase;
	private CancelOrderUseCase cancelOrderUseCase;
	private GetOrderUseCase getOrderUseCase;

	@BeforeEach
	void setUp() {
		createOrderUseCase = mock(CreateOrderUseCase.class);
		cancelOrderUseCase = mock(CancelOrderUseCase.class);
		getOrderUseCase = mock(GetOrderUseCase.class);

		OrderController controller = new OrderController(createOrderUseCase, cancelOrderUseCase, getOrderUseCase);
		// Levantamos MockMvc aislado solo para este controlador
		mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	@Test
	void deberiaCrearPedidoYDevolver201Created() throws Exception {
		// Given
		UUID id = UUID.randomUUID();
		Order createdOrder = new Order(id, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "PENDING");
		when(createOrderUseCase.createOrder(any(CreateOrderCommand.class))).thenReturn(createdOrder);

		String jsonRequest = """
				{
				    "productCode": "PROD-100",
				    "quantity": 2,
				    "totalAmount": 50.00,
				    "customerEmail": "cliente@test.com"
				}
				""";

		// When & Then
		mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(jsonRequest))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.orderId").value(id.toString()))
				.andExpect(jsonPath("$.status").value("PENDING")).andExpect(jsonPath("$.productCode").value("PROD-100"))
				.andExpect(jsonPath("$.quantity").value(2));

		verify(createOrderUseCase, times(1)).createOrder(any(CreateOrderCommand.class));
	}

	@Test
	void deberiaObtenerPedidoPorIdYDevolver200Ok() throws Exception {
		// Given
		UUID id = UUID.randomUUID();
		Order order = new Order(id, "PROD-100", 3, new BigDecimal("75.00"), "cliente@test.com", "CONFIRMED");
		when(getOrderUseCase.getOrderById(id)).thenReturn(order);

		// When & Then
		mockMvc.perform(get("/api/orders/{orderId}", id)).andExpect(status().isOk())
				.andExpect(jsonPath("$.orderId").value(id.toString()))
				.andExpect(jsonPath("$.status").value("CONFIRMED"))
				.andExpect(jsonPath("$.productCode").value("PROD-100")).andExpect(jsonPath("$.quantity").value(3));
	}

	@Test
	void deberiaListarPedidosYDevolver200Ok() throws Exception {
		// Given
		Order order1 = new Order(UUID.randomUUID(), "PROD-100", 1, new BigDecimal("25.00"), "a@test.com", "CONFIRMED");
		Order order2 = new Order(UUID.randomUUID(), "PROD-200", 4, new BigDecimal("100.00"), "b@test.com", "PENDING");
		when(getOrderUseCase.getOrders()).thenReturn(List.of(order1, order2));

		// When & Then
		mockMvc.perform(get("/api/orders")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].productCode").value("PROD-100"))
				.andExpect(jsonPath("$[1].productCode").value("PROD-200"));
	}

	@Test
	void deberiaAnularPedidoYDevolver200Ok() throws Exception {
		// Given
		UUID id = UUID.randomUUID();
		Order cancelledOrder = new Order(id, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "CANCELLED");
		when(cancelOrderUseCase.cancelOrder(id)).thenReturn(cancelledOrder);

		// When & Then
		mockMvc.perform(put("/api/orders/{orderId}", id)).andExpect(status().isOk())
				.andExpect(jsonPath("$.orderId").value(id.toString()))
				.andExpect(jsonPath("$.status").value("CANCELLED"));

		verify(cancelOrderUseCase, times(1)).cancelOrder(id);
	}
}
