package com.example.inventario.infrastructure.adapter.in.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.inventario.domain.model.ProductStock;
import com.example.inventario.domain.port.in.CheckStockUseCase;
import com.example.inventario.domain.port.in.CreateProductUseCase;
import com.example.inventario.domain.port.in.DecreaseStockUseCase;
import com.example.inventario.domain.port.in.GetStockQuantityUseCase;
import com.example.inventario.domain.port.in.IncreaseStockUseCase;

class InventoryControllerTest {

	private MockMvc mockMvc;
	private CheckStockUseCase checkStockUseCase;
	private DecreaseStockUseCase decreaseStockUseCase;
	private GetStockQuantityUseCase getStockQuantityUseCase;
	private CreateProductUseCase createProductUseCase;
	private IncreaseStockUseCase increaseStockUseCase;

	@BeforeEach
	void setUp() {
		checkStockUseCase = mock(CheckStockUseCase.class);
		decreaseStockUseCase = mock(DecreaseStockUseCase.class);
		getStockQuantityUseCase = mock(GetStockQuantityUseCase.class);
		createProductUseCase = mock(CreateProductUseCase.class);
		increaseStockUseCase = mock(IncreaseStockUseCase.class);

		InventoryController controller = new InventoryController(checkStockUseCase, decreaseStockUseCase,
				getStockQuantityUseCase, createProductUseCase, increaseStockUseCase);

		mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	@Test
	void deberiaComprobarDisponibilidadDeStockYDevolver200Ok() throws Exception {
		// Given
		when(checkStockUseCase.hasAvailableStock("PROD-100", 5)).thenReturn(true);

		// When & Then
		mockMvc.perform(get("/api/inventory/{productCode}", "PROD-100").param("quantity", "5"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.productCode").value("PROD-100"))
				.andExpect(jsonPath("$.available").value(true));

		verify(checkStockUseCase, times(1)).hasAvailableStock("PROD-100", 5);
	}

	@Test
	void deberiaDescontarStockYDevolver204NoContent() throws Exception {
		// When & Then
		mockMvc.perform(post("/api/inventory/{productCode}/decrease", "PROD-100").param("quantity", "3"))
				.andExpect(status().isNoContent());

		verify(decreaseStockUseCase, times(1)).decreaseStock("PROD-100", 3);
	}

	@Test
	void deberiaConsultarCantidadExactaYDevolver200Ok() throws Exception {
		// Given
		when(getStockQuantityUseCase.getAvailableQuantity("PROD-100")).thenReturn(47);

		// When & Then
		mockMvc.perform(get("/api/inventory/{productCode}/quantity", "PROD-100")).andExpect(status().isOk())
				.andExpect(jsonPath("$.productCode").value("PROD-100")).andExpect(jsonPath("$.quantity").value(47));

		verify(getStockQuantityUseCase, times(1)).getAvailableQuantity("PROD-100");
	}

	@Test
	void deberiaAumentarStockYDevolver204NoContent() throws Exception {
		// When & Then
		mockMvc.perform(post("/api/inventory/{productCode}/increase", "PROD-100").param("quantity", "10"))
				.andExpect(status().isNoContent());

		verify(increaseStockUseCase, times(1)).increaseStock("PROD-100", 10);
	}

	@Test
	void deberiaCrearProductoYDevolver201Created() throws Exception {
		// Given
		ProductStock createdProduct = new ProductStock("PROD-200", 100);
		when(createProductUseCase.createProduct("PROD-200", 100)).thenReturn(createdProduct);

		String jsonRequest = """
				{
				    "productCode": "PROD-200",
				    "quantity": 100
				}
				""";

		// When & Then
		mockMvc.perform(post("/api/inventory").contentType(MediaType.APPLICATION_JSON).content(jsonRequest))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.productCode").value("PROD-200"))
				.andExpect(jsonPath("$.quantity").value(100));

		verify(createProductUseCase, times(1)).createProduct("PROD-200", 100);
	}
}
