package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class OrdenService {

    // Estados que puede tener una orden.
    private static final List<String> ESTADOS_VALIDOS =
            List.of("procesando", "enviado", "entregado", "cancelado");

    private final OrdenRepository ordenRepository;
    private final DetalleOrdenRepository detalleOrdenRepository;
    private final CarritoRepository carritoRepository;
    private final DetalleCarritoRepository detalleCarritoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;

    public OrdenService(
            OrdenRepository ordenRepository,
            DetalleOrdenRepository detalleOrdenRepository,
            CarritoRepository carritoRepository,
            DetalleCarritoRepository detalleCarritoRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository) {

        this.ordenRepository = ordenRepository;
        this.detalleOrdenRepository = detalleOrdenRepository;
        this.carritoRepository = carritoRepository;
        this.detalleCarritoRepository = detalleCarritoRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
    }

    // ------------------------------------------------------------------
    // Pago con Webpay: la orden se crea "pendiente" y se confirma después.
    // ------------------------------------------------------------------

    // Crea la orden a partir del carrito SIN descontar stock ni vaciar el carrito.
    // Eso ocurre recién cuando Webpay aprueba el pago (confirmarPago).
    @Transactional
    public Orden crearOrdenPendiente(Long usuarioId, DatosEntrega datos) {

        Orden orden = prepararOrden(usuarioId, datos);

        orden.setEstado("pendiente");
        orden.setEstadoPago("pendiente");

        return ordenRepository.save(orden);
    }

    // Aplica el resultado del pago. Si la orden ya fue resuelta, no hace nada.
    @Transactional
    public Orden confirmarPago(String codigoOrden, boolean aprobado) {

        Orden orden = findByCodigo(codigoOrden);

        if (!"pendiente".equals(orden.getEstadoPago())) {
            return orden;
        }

        if (aprobado) {
            orden.setEstadoPago("aprobado");
            orden.setEstado("procesando");

            descontarStock(orden);

            if (orden.getUsuario() != null) {
                vaciarCarrito(orden.getUsuario().getId());
            }

        } else {
            orden.setEstadoPago("rechazado");
            orden.setEstado("cancelado");
        }

        return ordenRepository.save(orden);
    }

    // ------------------------------------------------------------------
    // Checkout anterior (sin pasarela). Se mantiene por compatibilidad.
    // ------------------------------------------------------------------

    @Transactional
    public Orden checkout(Long usuarioId, DatosEntrega datos) {

        Orden orden = prepararOrden(usuarioId, datos);

        orden.setEstado("procesando");
        orden.setEstadoPago("aprobado");

        Orden ordenGuardada = ordenRepository.save(orden);

        descontarStock(ordenGuardada);
        vaciarCarrito(usuarioId);

        return ordenGuardada;
    }

    // Valida datos y stock, y arma la orden con sus detalles y su total.
    private Orden prepararOrden(Long usuarioId, DatosEntrega datos) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() ->
                        new IllegalArgumentException("El usuario no existe."));

        validarEntrega(datos);

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() ->
                        new IllegalArgumentException("El usuario no tiene un carrito."));

        List<DetalleCarrito> productosCarrito =
                detalleCarritoRepository.findByCarritoId(carrito.getId());

        if (productosCarrito.isEmpty()) {
            throw new IllegalArgumentException("El carrito está vacío.");
        }

        Orden orden = new Orden();

        orden.setCodigoOrden("AW-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        orden.setUsuario(usuario);
        orden.setNombreCliente(datos.getNombreCliente().trim());
        orden.setApellidoCliente(datos.getApellidoCliente());
        orden.setCorreoCliente(datos.getCorreoCliente().trim());
        orden.setCalle(datos.getCalle().trim());
        orden.setDepartamento(datos.getDepartamento());
        orden.setRegion(datos.getRegion().trim());
        orden.setComuna(datos.getComuna().trim());
        orden.setIndicaciones(datos.getIndicaciones());

        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCarrito detalle : productosCarrito) {

            Producto producto = productoRepository.findById(
                    detalle.getProducto().getId()
            ).orElseThrow(() ->
                    new IllegalArgumentException("Uno de los productos ya no existe."));

            if (detalle.getCantidad() > producto.getStock()) {
                throw new IllegalArgumentException(
                        "Stock insuficiente para " + producto.getNombre()
                        + ". Stock disponible: " + producto.getStock()
                );
            }

            // El precio y el total se calculan siempre desde la base de datos.
            BigDecimal precio = precioFinal(producto);

            BigDecimal subtotal = precio.multiply(
                    BigDecimal.valueOf(detalle.getCantidad())
            );

            DetalleOrden detalleOrden = new DetalleOrden();

            detalleOrden.setProducto(producto);
            detalleOrden.setNombreProducto(producto.getNombre());
            detalleOrden.setCantidad(detalle.getCantidad());
            detalleOrden.setPrecioUnitario(precio);
            detalleOrden.setSubtotal(subtotal);

            orden.agregarDetalle(detalleOrden);

            total = total.add(subtotal);
        }

        orden.setTotal(total);

        return orden;
    }

    // Precio que paga el cliente. Regla de la tienda: los productos con más de
    // 10 unidades en stock llevan 10% de descuento automático (igual que en el
    // catálogo). Webpay cobra pesos enteros, por eso se redondea.
    // Si cambias la regla en el frontend, cámbiala también aquí.
    private BigDecimal precioFinal(Producto producto) {

        BigDecimal precio = producto.getPrecio();

        if (producto.getStock() > 10) {
            precio = precio.multiply(new BigDecimal("0.90"));
        }

        return precio.setScale(0, RoundingMode.HALF_UP);
    }

    // Descuenta del inventario las unidades de una orden.
    private void descontarStock(Orden orden) {

        for (DetalleOrden detalle : orden.getDetalles()) {

            Producto producto = productoRepository.findById(
                    detalle.getProducto().getId()
            ).orElse(null);

            if (producto != null) {
                producto.setStock(
                        Math.max(0, producto.getStock() - detalle.getCantidad())
                );
                productoRepository.save(producto);
            }
        }
    }

    // Vacía los productos del carrito de un usuario.
    private void vaciarCarrito(Long usuarioId) {

        carritoRepository.findByUsuarioId(usuarioId).ifPresent(carrito ->
                detalleCarritoRepository.deleteByCarritoId(carrito.getId())
        );
    }

    // ------------------------------------------------------------------

    // Cambiar el estado de una orden (uso de administración).
    @Transactional
    public Orden actualizarEstado(Long id, String nuevoEstado) {

        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new IllegalArgumentException("Debes indicar el nuevo estado.");
        }

        String estado = nuevoEstado.trim().toLowerCase();

        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new IllegalArgumentException(
                    "Estado no válido. Estados permitidos: " + ESTADOS_VALIDOS);
        }

        Orden orden = findById(id);
        String actual = orden.getEstado();

        // Las órdenes cerradas no se pueden modificar.
        if ("cancelado".equals(actual) || "entregado".equals(actual)) {
            throw new IllegalArgumentException(
                    "No se puede modificar una orden " + actual + ".");
        }

        if (estado.equals(actual)) {
            return orden;
        }

        // Si se cancela una orden pagada, devolver las unidades al inventario.
        // (Una orden pendiente o rechazada nunca descontó stock.)
        if ("cancelado".equals(estado) && "aprobado".equals(orden.getEstadoPago())) {
            for (DetalleOrden detalle : orden.getDetalles()) {

                Producto producto = productoRepository.findById(
                        detalle.getProducto().getId()
                ).orElse(null);

                if (producto != null) {
                    producto.setStock(
                            producto.getStock() + detalle.getCantidad()
                    );
                    productoRepository.save(producto);
                }
            }
        }

        orden.setEstado(estado);

        return ordenRepository.save(orden);
    }

    public List<Orden> findByUsuario(Long usuarioId) {

        if (!usuarioRepository.existsById(usuarioId)) {
            throw new IllegalArgumentException("El usuario no existe.");
        }

        return ordenRepository.findByUsuarioIdOrderByFechaCompraDesc(usuarioId);
    }

    public Orden findById(Long id) {
        return ordenRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("La orden no existe."));
    }

    public List<Orden> findAll() {
        return ordenRepository.findAllByOrderByFechaCompraDesc();
    }

    public Orden findByCodigo(String codigo) {
        return ordenRepository.findByCodigoOrden(codigo)
                .orElseThrow(() ->
                        new IllegalArgumentException("No existe una orden con ese código."));
    }

    private void validarEntrega(DatosEntrega datos) {

        if (datos == null) {
            throw new IllegalArgumentException("Debes ingresar los datos de entrega.");
        }

        if (datos.getNombreCliente() == null || datos.getNombreCliente().isBlank()) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio.");
        }

        if (datos.getCorreoCliente() == null ||
                !datos.getCorreoCliente().contains("@")) {
            throw new IllegalArgumentException("Debes ingresar un correo válido.");
        }

        if (datos.getCalle() == null || datos.getCalle().isBlank()) {
            throw new IllegalArgumentException("La calle es obligatoria.");
        }

        if (datos.getRegion() == null || datos.getRegion().isBlank()) {
            throw new IllegalArgumentException("La región es obligatoria.");
        }

        if (datos.getComuna() == null || datos.getComuna().isBlank()) {
            throw new IllegalArgumentException("La comuna es obligatoria.");
        }
    }

    // Datos que recibe el checkout.
    public static class DatosEntrega {

        private String nombreCliente;
        private String apellidoCliente;
        private String correoCliente;
        private String calle;
        private String departamento;
        private String region;
        private String comuna;
        private String indicaciones;

        public String getNombreCliente() { return nombreCliente; }
        public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }

        public String getApellidoCliente() { return apellidoCliente; }
        public void setApellidoCliente(String apellidoCliente) { this.apellidoCliente = apellidoCliente; }

        public String getCorreoCliente() { return correoCliente; }
        public void setCorreoCliente(String correoCliente) { this.correoCliente = correoCliente; }

        public String getCalle() { return calle; }
        public void setCalle(String calle) { this.calle = calle; }

        public String getDepartamento() { return departamento; }
        public void setDepartamento(String departamento) { this.departamento = departamento; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public String getComuna() { return comuna; }
        public void setComuna(String comuna) { this.comuna = comuna; }

        public String getIndicaciones() { return indicaciones; }
        public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    }
}