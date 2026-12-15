export interface OrderRequest {
  product: string;
  quantity: number;
}

export interface OrderCreated {
  orderId: number;
  product: string;
  quantity: number;
}

export interface Order {
  id: number;
  product: string;
  quantity: number;
  createdAt: string;
}

export interface Reservation {
  id: number;
  orderId: number;
  product: string;
  quantity: number;
  reservedAt: string;
}
