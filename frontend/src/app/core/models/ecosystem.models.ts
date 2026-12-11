export interface InventoryItem {
  id?: string;
  productCode: string;
  quantity: number;
  name?: string;
}

export interface AvailabilityResponse {
  productCode: string;
  available: boolean;
}

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED';

export interface Order {
  orderId: string;
  status: OrderStatus;
  productCode: string;
  quantity: number;
}

export interface CreateOrderRequest {
  productCode: string;
  quantity: number;
  totalAmount: number;
  customerEmail: string;
}

export interface ChatMessage {
  sender: 'user' | 'ai';
  text: string;
  timestamp: Date;
}

export interface ChatApiResponse {
  respuesta: string;
}