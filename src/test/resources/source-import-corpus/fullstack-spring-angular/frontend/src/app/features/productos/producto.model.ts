export interface ProductoDto {
    id: number;
    nombre: string;
}

export type ProductoResponse = ProductoDto | ErrorResponse;
