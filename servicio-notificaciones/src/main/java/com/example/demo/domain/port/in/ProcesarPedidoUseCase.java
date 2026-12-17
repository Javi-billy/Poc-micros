package com.example.demo.domain.port.in;

import com.example.demo.domain.model.Pedido;

public interface ProcesarPedidoUseCase {

	boolean procesar(Pedido pedido);
}
