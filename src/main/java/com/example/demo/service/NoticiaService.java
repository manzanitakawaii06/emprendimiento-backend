
package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.repository.NoticiaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class NoticiaService {

    private final NoticiaRepository noticiaRepository;

    public NoticiaService(NoticiaRepository noticiaRepository) {
        this.noticiaRepository = noticiaRepository;
    }

    public List<Noticia> findAll() {
        return noticiaRepository.findAll();
    }

    public Optional<Noticia> findById(Long id) {
        return noticiaRepository.findById(id);
    }

    public Optional<Noticia> findBySlug(String slug) {
        return noticiaRepository.findBySlug(slug);
    }

    @Transactional
    public Noticia create(NoticiaRequest request) {

        validarRequest(request);

        TarjetaRequest tarjeta = request.getTarjeta();

        String slug = tarjeta.getSlug().trim();

        if (noticiaRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException(
                    "Ya existe una noticia con ese slug."
            );
        }

        Noticia noticia = new Noticia();

        completarTarjeta(noticia, tarjeta);

        Articulo articulo = construirArticulo(request.getArticulo());

        noticia.setArticulo(articulo);

        return noticiaRepository.save(noticia);
    }

    @Transactional
    public Optional<Noticia> update(Long id, NoticiaRequest request) {

        validarRequest(request);

        return noticiaRepository.findById(id).map(noticia -> {

            TarjetaRequest tarjeta = request.getTarjeta();

            String slug = tarjeta.getSlug().trim();

            if (noticiaRepository.existsBySlugAndIdNot(slug, id)) {
                throw new IllegalArgumentException(
                        "Ese slug ya pertenece a otra noticia."
                );
            }

            completarTarjeta(noticia, tarjeta);

            Articulo nuevoArticulo = construirArticulo(
                    request.getArticulo()
            );

            Articulo articuloExistente = noticia.getArticulo();

            if (articuloExistente == null) {
                noticia.setArticulo(nuevoArticulo);
            } else {
                articuloExistente.setIntroduccion(
                        nuevoArticulo.getIntroduccion()
                );

                articuloExistente.getSecciones().clear();

                for (SeccionArticulo seccion :
                        nuevoArticulo.getSecciones()) {

                    articuloExistente.agregarSeccion(seccion);
                }
            }

            return noticiaRepository.save(noticia);
        });
    }

    @Transactional
    public boolean delete(Long id) {

        if (!noticiaRepository.existsById(id)) {
            return false;
        }

        noticiaRepository.deleteById(id);
        return true;
    }

    private void completarTarjeta(
            Noticia noticia,
            TarjetaRequest tarjeta) {

        noticia.setTitulo(tarjeta.getTitulo().trim());
        noticia.setSlug(tarjeta.getSlug().trim());
        noticia.setResumen(tarjeta.getResumen());
        noticia.setImagenPortada(tarjeta.getImagenPortada());
        noticia.setCategoria(tarjeta.getCategoria());
        noticia.setAutor(tarjeta.getAutor());

        noticia.setDestacado(
                tarjeta.getDestacado() != null
                        ? tarjeta.getDestacado()
                        : false
        );
    }

    private Articulo construirArticulo(ArticuloRequest datos) {

        Articulo articulo = new Articulo();

        articulo.setIntroduccion(datos.getIntroduccion());

        if (datos.getSecciones() != null) {

            int posicion = 1;

            for (SeccionRequest datosSeccion : datos.getSecciones()) {

                validarSeccion(datosSeccion);

                SeccionArticulo seccion = new SeccionArticulo();

                seccion.setTipo(datosSeccion.getTipo().trim());
                seccion.setContenido(datosSeccion.getContenido());
                seccion.setCaption(datosSeccion.getCaption());
                seccion.setOrden(posicion++);

                articulo.agregarSeccion(seccion);
            }
        }

        return articulo;
    }

    private void validarRequest(NoticiaRequest request) {

        if (request == null || request.getTarjeta() == null
                || request.getArticulo() == null) {
            throw new IllegalArgumentException(
                    "Debes proporcionar los datos de la tarjeta y del artículo."
            );
        }

        TarjetaRequest tarjeta = request.getTarjeta();

        if (tarjeta.getTitulo() == null || tarjeta.getTitulo().isBlank()) {
            throw new IllegalArgumentException(
                    "El título de la noticia es obligatorio."
            );
        }

        if (tarjeta.getSlug() == null || tarjeta.getSlug().isBlank()) {
            throw new IllegalArgumentException(
                    "El slug de la noticia es obligatorio."
            );
        }
    }

    private void validarSeccion(SeccionRequest seccion) {

        if (seccion.getTipo() == null || seccion.getTipo().isBlank()) {
            throw new IllegalArgumentException(
                    "Cada sección debe tener un tipo."
            );
        }

        List<String> tiposPermitidos = List.of(
                "parrafo", "subtitulo", "imagen"
        );

        if (!tiposPermitidos.contains(
                seccion.getTipo().trim().toLowerCase()
        )) {
            throw new IllegalArgumentException(
                    "Tipo de sección no válido. Usa parrafo, subtitulo o imagen."
            );
        }
    }

    // Estructura que recibe la API.

    public static class NoticiaRequest {

        private TarjetaRequest tarjeta;
        private ArticuloRequest articulo;

        public TarjetaRequest getTarjeta() { return tarjeta; }
        public void setTarjeta(TarjetaRequest tarjeta) {
            this.tarjeta = tarjeta;
        }

        public ArticuloRequest getArticulo() { return articulo; }
        public void setArticulo(ArticuloRequest articulo) {
            this.articulo = articulo;
        }
    }

    public static class TarjetaRequest {

        private String titulo;
        private String slug;
        private String resumen;
        private String imagenPortada;
        private String categoria;
        private String autor;
        private Boolean destacado;

        public String getTitulo() { return titulo; }
        public void setTitulo(String titulo) { this.titulo = titulo; }

        public String getSlug() { return slug; }
        public void setSlug(String slug) { this.slug = slug; }

        public String getResumen() { return resumen; }
        public void setResumen(String resumen) { this.resumen = resumen; }

        public String getImagenPortada() { return imagenPortada; }
        public void setImagenPortada(String imagenPortada) {
            this.imagenPortada = imagenPortada;
        }

        public String getCategoria() { return categoria; }
        public void setCategoria(String categoria) {
            this.categoria = categoria;
        }

        public String getAutor() { return autor; }
        public void setAutor(String autor) { this.autor = autor; }

        public Boolean getDestacado() { return destacado; }
        public void setDestacado(Boolean destacado) {
            this.destacado = destacado;
        }
    }

    public static class ArticuloRequest {

        private String introduccion;
        private List<SeccionRequest> secciones;

        public String getIntroduccion() { return introduccion; }
        public void setIntroduccion(String introduccion) {
            this.introduccion = introduccion;
        }

        public List<SeccionRequest> getSecciones() { return secciones; }
        public void setSecciones(List<SeccionRequest> secciones) {
            this.secciones = secciones;
        }
    }

    public static class SeccionRequest {

        private String tipo;
        private String contenido;
        private String caption;

        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }

        public String getContenido() { return contenido; }
        public void setContenido(String contenido) {
            this.contenido = contenido;
        }

        public String getCaption() { return caption; }
        public void setCaption(String caption) {
            this.caption = caption;
        }
    }
}
