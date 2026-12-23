
package com.example.demo.repository;

import com.example.demo.model.Orden;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrdenRepository extends JpaRepository<Orden, Long> {

    List<Orden> findByUsuarioIdOrderByFechaCompraDesc(Long usuarioId);

    Optional<Orden> findByCodigoOrden(String codigoOrden);

    boolean existsByCodigoOrden(String codigoOrden);

    // Obtener todas las órdenes, desde la más reciente.
    List<Orden> findAllByOrderByFechaCompraDesc();
}
