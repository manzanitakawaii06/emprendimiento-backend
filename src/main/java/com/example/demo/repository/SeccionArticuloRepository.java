
package com.example.demo.repository;

import com.example.demo.model.SeccionArticulo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SeccionArticuloRepository extends JpaRepository<SeccionArticulo, Long> {

    List<SeccionArticulo> findByArticuloIdOrderByOrdenAsc(Long articuloId);
}
