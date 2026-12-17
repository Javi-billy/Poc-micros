package com.example.pedidos.infrastructure.adapter.out.feign.inventory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Ajusta el import al nombre exacto del DTO que devuelve checkStock(...)
import com.example.pedidos.infrastructure.adapter.out.feign.inventory.InventoryFeignClient.StockResponse;

class InventoryFeignAdapterTest {

	private InventoryFeignClient feignClient;
	private InventoryFeignAdapter adapter;

	@BeforeEach
	void setUp() {
		feignClient = mock(InventoryFeignClient.class);
		adapter = new InventoryFeignAdapter(feignClient);
	}

	@Test
	void deberiaDevolverTrueCuandoHayStockDisponible() {
		// Given
		when(feignClient.checkStock("PROD-100", 2)).thenReturn(new StockResponse("PROD-100", true));

		// When
		boolean result = adapter.hasStock("PROD-100", 2);

		// Then
		assertTrue(result);
		verify(feignClient, times(1)).checkStock("PROD-100", 2);
	}

	@Test
	void deberiaDevolverFalseCuandoNoHayStockDisponible() {
		// Given
		when(feignClient.checkStock("PROD-100", 50)).thenReturn(new StockResponse("PROD-100", false));

		// When
		boolean result = adapter.hasStock("PROD-100", 50);

		// Then
		assertFalse(result);
	}

	@Test
	void deberiaDevolverFalseCuandoLaRespuestaEsNull() {
		// Given
		when(feignClient.checkStock("PROD-100", 2)).thenReturn(null);

		// When
		boolean result = adapter.hasStock("PROD-100", 2);

		// Then
		assertFalse(result);
	}
}
