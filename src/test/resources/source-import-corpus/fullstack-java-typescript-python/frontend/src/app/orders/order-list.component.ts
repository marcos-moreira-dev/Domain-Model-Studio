import { Component } from '@angular/core';
import { OrderApiService } from './order-api.service';

@Component({ selector: 'app-order-list', template: '' })
export class OrderListComponent {
    api!: OrderApiService;
}
