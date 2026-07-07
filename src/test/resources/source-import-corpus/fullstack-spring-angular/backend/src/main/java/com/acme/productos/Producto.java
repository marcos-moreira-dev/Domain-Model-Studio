package com.acme.productos;

@Entity
@Data
public class Producto {
    private Long id;
    private String nombre;

    @OneToMany(orphanRemoval = true, cascade = CascadeType.ALL)
    private List<ProductoDetalle> detalles;
}
