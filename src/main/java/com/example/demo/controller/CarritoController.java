package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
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

import com.example.demo.model.DetalleCarrito;
import com.example.demo.service.CarritoService;

@RestController
@RequestMapping("/api/v1/carritos")
@CrossOrigin(origins = "*")
public class CarritoController {

    private final CarritoService carritoService;

    public CarritoController(CarritoService carritoService) {
        this.carritoService = carritoService;
    }

    // Consultar el carrito de un usuario
    @GetMapping("/usuario/{usuarioId}")
    public List<DetalleCarrito> findByUsuario(
            @PathVariable Long usuarioId) {

        return carritoService.findByUsuario(usuarioId);
    }

    // Agregar un producto
    @PostMapping("/usuario/{usuarioId}/productos")
    public ResponseEntity<DetalleCarrito> addProduct(
            @PathVariable Long usuarioId,
            @RequestBody ProductoRequest request) {

        DetalleCarrito detalle = carritoService.addProduct(
                usuarioId,
                request.getProductoId(),
                request.getCantidad()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(detalle);
    }

    // Modificar cantidad de un producto
    @PutMapping("/usuario/{usuarioId}/productos/{productoId}")
    public ResponseEntity<DetalleCarrito> updateQuantity(
            @PathVariable Long usuarioId,
            @PathVariable Long productoId,
            @RequestBody CantidadRequest request) {

        return ResponseEntity.ok(
                carritoService.updateQuantity(
                        usuarioId,
                        productoId,
                        request.getCantidad()
                )
        );
    }

    // Eliminar un producto
    @DeleteMapping("/usuario/{usuarioId}/productos/{productoId}")
    public ResponseEntity<Void> removeProduct(
            @PathVariable Long usuarioId,
            @PathVariable Long productoId) {

        if (!carritoService.removeProduct(usuarioId, productoId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    // Vaciar el carrito
    @DeleteMapping("/usuario/{usuarioId}")
    public ResponseEntity<Void> clearCart(
            @PathVariable Long usuarioId) {

        if (!carritoService.clearCart(usuarioId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    public static class ProductoRequest {
        private Long productoId;
        private Integer cantidad;

        public Long getProductoId() {
            return productoId;
        }

        public void setProductoId(Long productoId) {
            this.productoId = productoId;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public void setCantidad(Integer cantidad) {
            this.cantidad = cantidad;
        }
    }

    public static class CantidadRequest {
        private Integer cantidad;

        public Integer getCantidad() {
            return cantidad;
        }

        public void setCantidad(Integer cantidad) {
            this.cantidad = cantidad;
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleValidationError(
            IllegalArgumentException error) {

        return ResponseEntity.badRequest().body(error.getMessage());
    }
}