
package com.example.demo.repository;

import com.example.demo.model.Noticia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface NoticiaRepository extends JpaRepository<Noticia, Long> {

    Optional<Noticia> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
