package com.example.demo.domain.port.in;

import com.example.demo.domain.model.Pedido;

public interface RegistrarPedidoUseCase {

	void registrarPedido(Pedido pedido, String tipoEvento);
	
}
