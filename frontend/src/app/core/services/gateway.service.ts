import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, interval, switchMap, startWith, takeWhile } from 'rxjs';
import { InventoryItem, AvailabilityResponse, Order, CreateOrderRequest, ChatApiResponse } from '../models/ecosystem.models';

@Injectable({ providedIn: 'root' })
export class GatewayService {
  private http = inject(HttpClient);
  // Vacío para usar el proxy /api/ de Nginx en Docker (puerto 4200 -> 8089)
  private readonly baseUrl = '';

  // --- INVENTARIO (ms-inventario) ---
  getProductQuantity(code: string): Observable<InventoryItem> {
    return this.http.get<InventoryItem>(`${this.baseUrl}/api/inventory/${code}/quantity`);
  }

  checkAvailability(code: string, quantity: number): Observable<AvailabilityResponse> {
    return this.http.get<AvailabilityResponse>(`${this.baseUrl}/api/inventory/${code}?quantity=${quantity}`);
  }

  createProduct(item: InventoryItem): Observable<InventoryItem> {
    return this.http.post<InventoryItem>(`${this.baseUrl}/api/inventory`, item);
  }

  increaseStock(code: string, quantity: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/api/inventory/${code}/increase?quantity=${quantity}`, {});
  }

  decreaseStock(code: string, quantity: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/api/inventory/${code}/decrease?quantity=${quantity}`, {});
  }

  // --- PEDIDOS Y SAGA (ms-pedidos) ---
  getOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.baseUrl}/api/orders`);
  }

  watchOrdersSaga(): Observable<Order[]> {
    return interval(2000).pipe(
      startWith(0),
      switchMap(() => this.getOrders()),
      takeWhile((orders) => orders.some((o) => o.status === 'PENDING'), true)
    );
  }

  createOrder(order: CreateOrderRequest): Observable<Order> {
    return this.http.post<Order>(`${this.baseUrl}/api/orders`, order);
  }

  cancelOrder(orderId: string): Observable<Order> {
    return this.http.put<Order>(`${this.baseUrl}/api/orders/${orderId}`, {});
  }

  // --- ASISTENTE IA (ms-asistente-ia + Ollama) ---
  sendChatPrompt(prompt: string): Observable<ChatApiResponse> {
    return this.http.post<ChatApiResponse>(`${this.baseUrl}/api/ai/chat`, { mensaje: prompt });
  }
}
