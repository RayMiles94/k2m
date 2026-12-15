import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of, switchMap, timer } from 'rxjs';
import { Order, Reservation } from './models';
import { OrderService } from './order.service';

interface OrderRow extends Order {
  reserved: boolean;
}

@Component({
  selector: 'app-root',
  imports: [FormsModule, DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly service = inject(OrderService);

  protected product = 'Laptop';
  protected quantity = 1;

  protected readonly sending = signal(false);
  protected readonly message = signal<{ type: 'ok' | 'error'; text: string } | null>(null);
  protected readonly gatewayUp = signal(true);
  protected readonly orders = signal<Order[]>([]);
  protected readonly reservations = signal<Reservation[]>([]);

  /** An order is "Reserved" once inventory-service consumed its Kafka event. */
  protected readonly rows = computed<OrderRow[]>(() => {
    const reserved = new Set(this.reservations().map((r) => r.orderId));
    return [...this.orders()]
      .sort((a, b) => b.id - a.id)
      .map((o) => ({ ...o, reserved: reserved.has(o.id) }));
  });

  constructor() {
    // poll every 3 s so the async Kafka flow becomes visible: Pending -> Reserved
    timer(0, 3000)
      .pipe(
        switchMap(() =>
          forkJoin({
            orders: this.service.orders(),
            reservations: this.service.reservations(),
          }).pipe(catchError(() => of(null))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((data) => {
        this.gatewayUp.set(data !== null);
        if (data) {
          this.orders.set(data.orders);
          this.reservations.set(data.reservations);
        }
      });
  }

  protected submit(): void {
    if (!this.product.trim() || this.quantity < 1) {
      return;
    }
    this.sending.set(true);
    this.message.set(null);
    this.service.create({ product: this.product.trim(), quantity: this.quantity }).subscribe({
      next: (created) => {
        this.sending.set(false);
        this.message.set({ type: 'ok', text: `Order #${created.orderId} accepted and sent to Kafka.` });
      },
      error: (err: HttpErrorResponse) => {
        this.sending.set(false);
        this.message.set({
          type: 'error',
          text: err.status === 0 ? 'Gateway unreachable (is it running on port 8080?).' : `Error ${err.status}`,
        });
      },
    });
  }
}
