
package com.example.demo.service;

import com.example.demo.model.Carrito;
import com.example.demo.model.DetalleCarrito;
import com.example.demo.model.Producto;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CarritoRepository;
import com.example.demo.repository.DetalleCarritoRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CarritoService {

    private final CarritoRepository carritoRepository;
    private final DetalleCarritoRepository detalleRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;

    public CarritoService(
            CarritoRepository carritoRepository,
            DetalleCarritoRepository detalleRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository) {

        this.carritoRepository = carritoRepository;
        this.detalleRepository = detalleRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
    }

    // Consultar el contenido del carrito de un usuario
    public List<DetalleCarrito> findByUsuario(Long usuarioId) {

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElse(null);

        if (carrito == null) {
            return List.of();
        }

        return detalleRepository.findByCarritoId(carrito.getId());
    }

    // Agregar un producto al carrito
    @Transactional
    public DetalleCarrito addProduct(
            Long usuarioId,
            Long productoId,
            Integer cantidad) {

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero."
            );
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario no existe."
                ));

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto no existe."
                ));

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseGet(() -> {
                    Carrito nuevo = new Carrito();
                    nuevo.setUsuario(usuario);
                    return carritoRepository.save(nuevo);
                });

        DetalleCarrito detalle = detalleRepository
                .findByCarritoIdAndProductoId(
                        carrito.getId(), productoId
                )
                .orElse(null);

        int nuevaCantidad = cantidad;

        if (detalle != null) {
            nuevaCantidad += detalle.getCantidad();
        } else {
            detalle = new DetalleCarrito();
            detalle.setCarrito(carrito);
            detalle.setProducto(producto);
        }

        if (nuevaCantidad > producto.getStock()) {
            throw new IllegalArgumentException(
                    "No hay stock suficiente. Stock disponible: "
                            + producto.getStock()
            );
        }

        detalle.setCantidad(nuevaCantidad);

        return detalleRepository.save(detalle);
    }

    // Modificar la cantidad de un producto
    @Transactional
    public DetalleCarrito updateQuantity(
            Long usuarioId,
            Long productoId,
            Integer cantidad) {

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero."
            );
        }

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario no tiene un carrito."
                ));

        DetalleCarrito detalle = detalleRepository
                .findByCarritoIdAndProductoId(
                        carrito.getId(), productoId
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto no está en el carrito."
                ));

        if (cantidad > detalle.getProducto().getStock()) {
            throw new IllegalArgumentException(
                    "No hay stock suficiente. Stock disponible: "
                            + detalle.getProducto().getStock()
            );
        }

        detalle.setCantidad(cantidad);

        return detalleRepository.save(detalle);
    }

    // Eliminar un producto del carrito
    @Transactional
    public boolean removeProduct(Long usuarioId, Long productoId) {

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElse(null);

        if (carrito == null) {
            return false;
        }

        DetalleCarrito detalle = detalleRepository
                .findByCarritoIdAndProductoId(
                        carrito.getId(), productoId
                )
                .orElse(null);

        if (detalle == null) {
            return false;
        }

        detalleRepository.delete(detalle);
        return true;
    }

    // Vaciar el carrito
    @Transactional
    public boolean clearCart(Long usuarioId) {

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElse(null);

        if (carrito == null) {
            return false;
        }

        detalleRepository.deleteByCarritoId(carrito.getId());
        return true;
    }
}
