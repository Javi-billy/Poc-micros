package com.example.pedidos.infrastructure.adapter.out.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.pedidos.domain.model.Order;

class OrderPersistenceAdapterTest {

	private SpringDataOrderRepository repository;
	private OrderPersistenceAdapter adapter;

	@BeforeEach
	void setUp() {
		repository = mock(SpringDataOrderRepository.class);
		adapter = new OrderPersistenceAdapter(repository);
	}

	@Test
	void deberiaMapearYGuardarOrderCorrectamente() {
		// Given
		UUID id = UUID.randomUUID();
		Order domainOrder = new Order(id, "PROD-100", 2, new BigDecimal("50.00"), "cliente@test.com", "PENDING");
		when(repository.save(any(OrderJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// When
		Order savedOrder = adapter.save(domainOrder);

		// Then
		ArgumentCaptor<OrderJpaEntity> entityCaptor = ArgumentCaptor.forClass(OrderJpaEntity.class);
		verify(repository, times(1)).save(entityCaptor.capture());

		OrderJpaEntity capturedEntity = entityCaptor.getValue();
		assertEquals(id, capturedEntity.getId());
		assertEquals("PROD-100", capturedEntity.getProductCode());
		assertEquals("PENDING", capturedEntity.getStatus());

		assertEquals(id, savedOrder.getId());
		assertEquals("PENDING", savedOrder.getStatus());
	}

	@Test
	void deberiaBuscarPorIdYMapearADominio() {
		// Given
		UUID id = UUID.randomUUID();
		OrderJpaEntity entity = new OrderJpaEntity();
		entity.setId(id);
		entity.setProductCode("PROD-200");
		entity.setQuantity(5);
		entity.setTotalAmount(new BigDecimal("100.00"));
		entity.setCustomerEmail("test@mail.com");
		entity.setStatus("CONFIRMED");

		when(repository.findById(id)).thenReturn(Optional.of(entity));

		// When
		Optional<Order> result = adapter.findById(id);

		// Then
		assertTrue(result.isPresent());
		assertEquals("PROD-200", result.get().getProductCode());
		assertEquals("CONFIRMED", result.get().getStatus());
	}

	@Test
	void deberiaListarYMapearTodosLosPedidos() {
		// Given
		OrderJpaEntity entity = new OrderJpaEntity();
		entity.setId(UUID.randomUUID());
		entity.setProductCode("PROD-100");
		entity.setQuantity(1);
		entity.setTotalAmount(new BigDecimal("25.00"));
		entity.setCustomerEmail("a@test.com");
		entity.setStatus("PENDING");

		when(repository.findAll()).thenReturn(List.of(entity));

		// When
		List<Optional<Order>> result = adapter.list();

		// Then
		assertEquals(1, result.size());
		assertTrue(result.get(0).isPresent());
		assertEquals("PROD-100", result.get(0).get().getProductCode());
	}
}
