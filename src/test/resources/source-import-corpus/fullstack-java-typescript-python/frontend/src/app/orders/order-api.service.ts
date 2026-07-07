import { Injectable } from '@angular/core';
import { OrderDto } from './order.model';

@Injectable({ providedIn: 'root' })
export class OrderApiService {
    constructor(private http: HttpClient) {}

    list(): Observable<OrderDto[]> {
        return this.http.get<OrderDto[]>('/api/orders');
    }
}
