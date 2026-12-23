
package com.example.demo.repository;

import com.example.demo.model.Articulo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ArticuloRepository extends JpaRepository<Articulo, Long> {

    Optional<Articulo> findByNoticiaId(Long noticiaId);
}
