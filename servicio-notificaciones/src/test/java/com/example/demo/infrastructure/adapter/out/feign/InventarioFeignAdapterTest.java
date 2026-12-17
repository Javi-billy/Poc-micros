package com.example.demo.infrastructure.adapter.out.feign;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventarioFeignAdapterTest {

	private InventoryFeignClient inventoryFeignClient;
	private InventarioFeignAdapter adapter;

	@BeforeEach
	void setUp() {
		inventoryFeignClient = mock(InventoryFeignClient.class);
		adapter = new InventarioFeignAdapter(inventoryFeignClient);
	}

	@Test
	void deberiaLlamarADecreaseStockEnClienteFeign() {
		// When
		adapter.descontarStock("PROD-100", 3);

		// Then
		verify(inventoryFeignClient, times(1)).decreaseStock("PROD-100", 3);
	}

	@Test
	void deberiaLlamarAIncreaseStockEnClienteFeign() {
		// When
		adapter.incrementarStock("PROD-100", 3);

		// Then
		verify(inventoryFeignClient, times(1)).increaseStock("PROD-100", 3);
	}

	@Test
	void deberiaPropagarExcepcionCuandoFallaInventario() {
		// Given
		doThrow(new RuntimeException("Error 503 ms-inventario")).when(inventoryFeignClient).decreaseStock("PROD-100",
				3);

		// When & Then: Importante para que @RetryableTopic capture el error y reintente
		assertThrows(RuntimeException.class, () -> adapter.descontarStock("PROD-100", 3));
	}
}
