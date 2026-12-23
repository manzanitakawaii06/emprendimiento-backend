package com.example.demo.controller;

import cl.transbank.common.IntegrationType;
import cl.transbank.webpay.common.WebpayOptions;
import cl.transbank.webpay.webpayplus.WebpayPlus;

import com.example.demo.model.Orden;
import com.example.demo.service.OrdenService;
import com.example.demo.service.OrdenService.DatosEntrega;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pagos con Webpay Plus (Transbank) en ambiente de INTEGRACIÓN (solo pruebas).
 *
 * Flujo:
 *  1. El front llama a  POST /api/pagos/webpay/usuario/{id}/crear
 *     -> se crea la orden en estado "pendiente" y se pide un token a Transbank.
 *  2. El front redirige al navegador a la url de Webpay con ese token.
 *  3. Webpay devuelve al cliente a  /api/pagos/webpay/retorno
 *     -> se confirma el pago, se actualiza la orden y se redirige al front.
 */
@RestController
@RequestMapping("/api/pagos/webpay")
@CrossOrigin(origins = "*")
public class PagoController {

    private final OrdenService ordenService;
    private final WebpayPlus.Transaction tx;
    private final String returnUrl;
    private final String frontendUrl;

    // Credenciales públicas de pruebas de Transbank (Webpay Plus, integración).
    private static final String CODIGO_COMERCIO_PRUEBAS = "597055555532";
    private static final String LLAVE_PRUEBAS =
            "579B532A7440BB0C9079DED94D31EA1615BACEB56610332264630D42D0A36B1C";

    // Configuración por variables de entorno (o application.properties):
    //   WEBPAY_LIVE=true            -> producción (por defecto: false = pruebas)
    //   WEBPAY_COMMERCE_CODE=...    -> código de comercio del dueño del negocio
    //   WEBPAY_API_KEY=...          -> llave secreta del dueño del negocio
    //   WEBPAY_RETURN_URL=...       -> https://TU-DOMINIO/api/pagos/webpay/retorno
    //   APP_FRONTEND_URL=...        -> https://TU-DOMINIO
    public PagoController(
            OrdenService ordenService,
            @Value("${webpay.live:false}") boolean live,
            @Value("${webpay.commerce-code:" + CODIGO_COMERCIO_PRUEBAS + "}") String commerceCode,
            @Value("${webpay.api-key:" + LLAVE_PRUEBAS + "}") String apiKey,
            @Value("${webpay.return-url:http://localhost:8080/api/pagos/webpay/retorno}") String returnUrl,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {

        // Seguridad: en producción no se aceptan credenciales de prueba ni URLs sin HTTPS.
        if (live) {
            if (CODIGO_COMERCIO_PRUEBAS.equals(commerceCode) || LLAVE_PRUEBAS.equals(apiKey)) {
                throw new IllegalStateException(
                        "WEBPAY_LIVE=true pero se están usando las credenciales de PRUEBA. "
                        + "Configura WEBPAY_COMMERCE_CODE y WEBPAY_API_KEY con las del comercio.");
            }
            if (!returnUrl.startsWith("https://") || !frontendUrl.startsWith("https://")) {
                throw new IllegalStateException(
                        "En producción WEBPAY_RETURN_URL y APP_FRONTEND_URL deben usar https://");
            }
        }

        this.ordenService = ordenService;
        this.returnUrl = returnUrl;
        this.frontendUrl = frontendUrl;
        this.tx = new WebpayPlus.Transaction(new WebpayOptions(
                commerceCode,
                apiKey,
                live ? IntegrationType.LIVE : IntegrationType.TEST));
    }

    // 1) Crear la orden pendiente y la transacción en Webpay.
    @PostMapping("/usuario/{usuarioId}/crear")
    public ResponseEntity<Map<String, Object>> crear(
            @PathVariable Long usuarioId,
            @RequestBody DatosEntrega datos) {

        // El monto lo calcula el backend desde el carrito guardado en la base.
        Orden orden = ordenService.crearOrdenPendiente(usuarioId, datos);

        try {
            double monto = orden.getTotal().doubleValue();

            // buyOrder y sessionId llevan el código de la orden.
            var respuesta = tx.create(
                    orden.getCodigoOrden(),
                    orden.getCodigoOrden(),
                    monto,
                    returnUrl);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("token", respuesta.getToken());
            body.put("url", respuesta.getUrl());
            body.put("codigoOrden", orden.getCodigoOrden());
            body.put("monto", monto);

            return ResponseEntity.ok(body);

        } catch (Exception e) {
            // Si Transbank no responde, la orden no queda colgada.
            ordenService.confirmarPago(orden.getCodigoOrden(), false);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo iniciar el pago con Webpay. Intenta nuevamente.");
        }
    }

    // 2) Webpay devuelve al cliente aquí. En integración llega por POST; se acepta también GET.
    @RequestMapping(value = "/retorno",
            method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<Void> retorno(
            @RequestParam(value = "token_ws", required = false) String tokenWs,
            @RequestParam(value = "TBK_TOKEN", required = false) String tbkToken,
            @RequestParam(value = "TBK_ORDEN_COMPRA", required = false) String tbkOrden,
            @RequestParam(value = "TBK_ID_SESION", required = false) String tbkSesion) {

        String codigo = null;
        boolean aprobado = false;

        if (tokenWs != null && tbkToken == null) {
            // Flujo normal: el cliente pagó (o fue rechazado) en Webpay.
            try {
                var resultado = tx.commit(tokenWs);
                codigo = resultado.getBuyOrder();

                Orden orden = ordenService.findByCodigo(codigo);
                long cobrado = Math.round(resultado.getAmount());

                aprobado = "AUTHORIZED".equals(resultado.getStatus())
                        && resultado.getResponseCode() == 0
                        && cobrado == orden.getTotal().longValue();

            } catch (Exception e) {
                // Por ejemplo, si se recarga la página de retorno y el token ya se confirmó.
                try {
                    codigo = tx.status(tokenWs).getBuyOrder();
                } catch (Exception ignorada) {
                    codigo = null;
                }
            }

        } else if (tbkOrden != null) {
            // El cliente anuló la compra en Webpay.
            codigo = tbkOrden;

        } else if (tbkSesion != null) {
            // Se agotó el tiempo del formulario de Webpay.
            codigo = tbkSesion;
        }

        if (codigo != null) {
            // Si la orden ya estaba resuelta, no se modifica (idempotente).
            ordenService.confirmarPago(codigo, aprobado);
        }

        return redirigirAlFront(codigo);
    }

    private ResponseEntity<Void> redirigirAlFront(String codigo) {
        String destino = frontendUrl + "/resultado-pago";

        destino += (codigo != null)
                ? "?orden=" + URLEncoder.encode(codigo, StandardCharsets.UTF_8)
                : "?error=1";

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(destino))
                .build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleValidationError(
            IllegalArgumentException error) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error.getMessage());
    }
}