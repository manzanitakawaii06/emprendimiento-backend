package com.example.demo.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.Category;
import com.example.demo.model.Producto;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoryRepository categoryRepository;

    public ProductoService(
            ProductoRepository productoRepository,
            CategoryRepository categoryRepository) {
        this.productoRepository = productoRepository;
        this.categoryRepository = categoryRepository;
    }

    // Obtener todos los productos
    public List<Producto> findAll() {
        return productoRepository.findAll();
    }

    // Buscar un producto por ID
    public Optional<Producto> findById(Long id) {
        return productoRepository.findById(id);
    }

    // Crear un producto
    public Producto create(Producto producto) {
        validateProducto(producto);

        if (productoRepository.existsByCodigoBarras(
                producto.getCodigoBarras())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un producto con ese codigo de barras");
        }

        Category categoria = findCategory(producto);

        producto.setId(null);
        producto.setCategoria(categoria);

        return productoRepository.save(producto);
    }

    // Actualizar un producto
    public Optional<Producto> update(Long id, Producto producto) {
        Optional<Producto> resultado = productoRepository.findById(id);

        if (resultado.isEmpty()) {
            return Optional.empty();
        }

        validateProducto(producto);

        if (productoRepository.existsByCodigoBarrasAndIdNot(
                producto.getCodigoBarras(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ese codigo de barras ya pertenece a otro producto");
        }

        Category categoria = findCategory(producto);
        Producto existente = resultado.get();

        existente.setNombre(producto.getNombre());
        existente.setPrecio(producto.getPrecio());
        existente.setStock(producto.getStock());
        existente.setCategoria(categoria);
        existente.setCodigoBarras(producto.getCodigoBarras());
        existente.setDescripcion(producto.getDescripcion());
        existente.setImagen(producto.getImagen());

        return Optional.of(productoRepository.save(existente));
    }

    // Eliminar un producto
    public boolean delete(Long id) {
        if (!productoRepository.existsById(id)) {
            return false;
        }

        productoRepository.deleteById(id);
        return true;
    }

    // Comprobar que los datos del producto sean validos
    private void validateProducto(Producto producto) {

        if (producto.getNombre() == null
                || producto.getNombre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre es obligatorio");
        }

        if (producto.getPrecio() == null
                || producto.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El precio debe ser mayor que cero");
        }

        if (producto.getStock() == null || producto.getStock() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock no puede ser negativo");
        }

        if (producto.getCodigoBarras() == null
                || producto.getCodigoBarras().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El codigo de barras es obligatorio");
        }

        if (producto.getCategoria() == null
                || producto.getCategoria().getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar el ID de una categoria");
        }
    }

    // Buscar la categoria existente en MySQL
    private Category findCategory(Producto producto) {
        return categoryRepository.findById(
                producto.getCategoria().getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La categoria indicada no existe"));
    }
}