package com.example.demo.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.model.Noticia;
import com.example.demo.service.NoticiaService;
import com.example.demo.service.NoticiaService.NoticiaRequest;

@RestController
@RequestMapping("/api/v1/noticias")
@CrossOrigin(origins = "*")
public class NoticiaController {

    private final NoticiaService noticiaService;

    public NoticiaController(NoticiaService noticiaService) {
        this.noticiaService = noticiaService;
    }

    // Obtener todas las noticias.
    @GetMapping
    public List<Noticia> findAll() {
        return noticiaService.findAll();
    }

    // Obtener una noticia por su ID.
    @GetMapping("/{id}")
    public ResponseEntity<Noticia> findById(@PathVariable Long id) {
        return noticiaService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Obtener una noticia y su artículo mediante el slug.
    @GetMapping("/slug/{slug}")
    public ResponseEntity<Noticia> findBySlug(@PathVariable String slug) {
        return noticiaService.findBySlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Crear una noticia con su artículo y secciones.
    @PostMapping
    public ResponseEntity<Noticia> create(
            @RequestBody NoticiaRequest request) {

        Noticia creada = noticiaService.create(request);

        return ResponseEntity
                .created(URI.create("/api/v1/noticias/" + creada.getId()))
                .body(creada);
    }

    // Actualizar una noticia completa.
    @PutMapping("/{id}")
    public ResponseEntity<Noticia> update(
            @PathVariable Long id,
            @RequestBody NoticiaRequest request) {

        return noticiaService.update(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar una noticia y sus datos relacionados.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        if (!noticiaService.delete(id)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleValidationError(
            IllegalArgumentException error) {

        return ResponseEntity
                .badRequest()
                .body(error.getMessage());
    }
}