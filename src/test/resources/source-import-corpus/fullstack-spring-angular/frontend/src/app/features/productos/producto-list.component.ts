import { Component } from '@angular/core';

@Component({ selector: 'app-productos', templateUrl: './producto-list.component.html' })
export class ProductoListComponent {
    api!: ProductoApiService;
}
