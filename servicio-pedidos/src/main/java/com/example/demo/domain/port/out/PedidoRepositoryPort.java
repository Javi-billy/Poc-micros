package com.example.demo.domain.port.out;

import com.example.demo.domain.model.Pedido;

public interface PedidoRepositoryPort {
	
	void guardar(Pedido pedido, String tipoEvento);
}
