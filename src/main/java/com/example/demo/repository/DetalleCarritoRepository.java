
package com.example.demo.repository;

import com.example.demo.model.DetalleCarrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DetalleCarritoRepository
        extends JpaRepository<DetalleCarrito, Long> {

    List<DetalleCarrito> findByCarritoId(Long carritoId);

    Optional<DetalleCarrito> findByCarritoIdAndProductoId(
            Long carritoId,
            Long productoId
    );

    void deleteByCarritoId(Long carritoId);
}
