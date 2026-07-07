import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ProductoApiService {
    constructor(private http: HttpClient) {}

    listar(): Observable<ProductoDto[]> {
        return this.http.get<ProductoDto[]>('/api/productos');
    }
}
