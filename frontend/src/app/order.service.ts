import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { Order, OrderCreated, OrderRequest, Reservation } from './models';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);

  /** POST /orders -> gateway -> order-service -> MariaDB + Kafka */
  create(request: OrderRequest): Observable<OrderCreated> {
    return this.http.post<OrderCreated>(`${API_URL}/orders`, request);
  }

  /** GET /orders -> gateway -> order-service (orders_db) */
  orders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${API_URL}/orders`);
  }

  /** GET /reservations -> gateway -> inventory-service (inventory_db, filled by Kafka) */
  reservations(): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(`${API_URL}/reservations`);
  }
}
