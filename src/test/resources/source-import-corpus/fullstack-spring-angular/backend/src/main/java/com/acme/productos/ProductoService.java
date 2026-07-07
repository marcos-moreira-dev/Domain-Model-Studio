package com.acme.productos;

@Service
@RequiredArgsConstructor
public class ProductoService {
    private final ProductoRepository repository;

    public List<ProductoDto> listar() {
        return List.of();
    }
}
