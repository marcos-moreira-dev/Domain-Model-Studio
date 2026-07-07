package com.acme.productos;

@Repository
public interface ProductoRepository {
    Producto findById(Long id);
}
