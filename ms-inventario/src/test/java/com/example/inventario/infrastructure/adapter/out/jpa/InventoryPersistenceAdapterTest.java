package com.example.inventario.infrastructure.adapter.out.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.inventario.domain.model.ProductStock;

class InventoryPersistenceAdapterTest {

	private SpringDataProductStockRepository repository;
	private InventoryPersistenceAdapter adapter;

	@BeforeEach
	void setUp() {
		repository = mock(SpringDataProductStockRepository.class);
		adapter = new InventoryPersistenceAdapter(repository);
	}

	@Test
	void deberiaEncontrarProductoPorCodigoYMapearADominio() {
		// Given
		ProductStockJpaEntity entity = new ProductStockJpaEntity("PROD-100", 50);
		when(repository.findById("PROD-100")).thenReturn(Optional.of(entity));

		// When
		Optional<ProductStock> result = adapter.findByProductCode("PROD-100");

		// Then
		assertTrue(result.isPresent());
		assertEquals("PROD-100", result.get().getProductCode());
		assertEquals(50, result.get().getAvailableQuantity());
		verify(repository, times(1)).findById("PROD-100");
	}

	@Test
	void deberiaDevolverOptionalVacioCuandoProductoNoExiste() {
		// Given
		when(repository.findById("INEXISTENTE")).thenReturn(Optional.empty());

		// When
		Optional<ProductStock> result = adapter.findByProductCode("INEXISTENTE");

		// Then
		assertTrue(result.isEmpty());
	}

	@Test
	void deberiaCrearNuevaEntidadCuandoProductoNoExisteEnBd() {
		// Given
		ProductStock nuevoProducto = new ProductStock("PROD-200", 100);
		when(repository.findById("PROD-200")).thenReturn(Optional.empty());
		when(repository.save(any(ProductStockJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// When
		ProductStock saved = adapter.save(nuevoProducto);

		// Then
		ArgumentCaptor<ProductStockJpaEntity> captor = ArgumentCaptor.forClass(ProductStockJpaEntity.class);
		verify(repository, times(1)).save(captor.capture());

		assertEquals("PROD-200", captor.getValue().getProductCode());
		assertEquals(100, captor.getValue().getAvailableQuantity());
		assertEquals("PROD-200", saved.getProductCode());
		assertEquals(100, saved.getAvailableQuantity());
	}

	@Test
	void deberiaActualizarEntidadExistenteConservandoInstanciaParaOptimisticLocking() {
		// Given: Simulamos que la entidad ya existe en BD (con su @Version interno)
		ProductStockJpaEntity entidadExistente = new ProductStockJpaEntity("PROD-100", 50);
		when(repository.findById("PROD-100")).thenReturn(Optional.of(entidadExistente));
		when(repository.save(any(ProductStockJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		ProductStock stockActualizado = new ProductStock("PROD-100", 47);

		// When
		ProductStock saved = adapter.save(stockActualizado);

		// Then
		ArgumentCaptor<ProductStockJpaEntity> captor = ArgumentCaptor.forClass(ProductStockJpaEntity.class);
		verify(repository, times(1)).save(captor.capture());

		// Verificamos que reutiliza la MISMA instancia recuperada de BD (no crea una
		// nueva que perdería el @Version)
		assertSame(entidadExistente, captor.getValue());
		assertEquals(47, captor.getValue().getAvailableQuantity());
		assertEquals(47, saved.getAvailableQuantity());
	}
}
