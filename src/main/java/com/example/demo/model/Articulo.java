
package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "articulos")
public class Articulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "noticia_id", nullable = false, unique = true)
    @JsonIgnore
    private Noticia noticia;

    @Column(columnDefinition = "TEXT")
    private String introduccion;

    @OneToMany(mappedBy = "articulo",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("orden ASC")
    private List<SeccionArticulo> secciones = new ArrayList<>();

    public Articulo() {
    }

    public void agregarSeccion(SeccionArticulo seccion) {
        secciones.add(seccion);
        seccion.setArticulo(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Noticia getNoticia() { return noticia; }
    public void setNoticia(Noticia noticia) { this.noticia = noticia; }

    public String getIntroduccion() { return introduccion; }
    public void setIntroduccion(String introduccion) { this.introduccion = introduccion; }

    public List<SeccionArticulo> getSecciones() { return secciones; }
    public void setSecciones(List<SeccionArticulo> secciones) {
        this.secciones = secciones;
    }
}
