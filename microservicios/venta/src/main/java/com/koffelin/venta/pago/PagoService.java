package com.koffelin.venta.pago;

import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.repository.VentaRepository;
import com.koffelin.venta.service.CompraService;
import com.koffelin.venta.service.Horario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.NoSuchElementException;

/**
 * Pago en línea. El pedido se guarda antes de pagar, con su stock reservado, y recién se recibe cuando Transbank
 * confirma el pago. Si no se paga, el stock vuelve.
 *
 * <p>La persona puede cerrar el navegador y la red puede fallar en cualquier paso, así que lo que llega desde
 * el teléfono nunca basta: siempre decide lo que responde Transbank.
 */
@Service
public class PagoService {
    
    private static final Logger log = LoggerFactory.getLogger(PagoService.class);
    
    /** El formulario dura hasta 10 minutos en pruebas y hay 5 para abrirlo. */
    static final Duration PLAZO = Duration.ofMinutes(16);
    
    private final WebpayClient webpay;
    private final VentaRepository ventas;
    private final CompraService compras;
    private final Horario horario;
    
    public PagoService(WebpayClient webpay, VentaRepository ventas, CompraService compras, Horario horario) {
        this.webpay = webpay;
        this.ventas = ventas;
        this.compras = compras;
        this.horario = horario;
    }
    
    /** Crea el cobro en Transbank. Si ya se había creado, porque la app reintentó, no hace nada. */
    public Venta iniciar(Venta venta, String retorno) {
        Pago pago = venta.getPago();
        if (pago == null || pago.getEstado() != EstadoPago.INICIADO || pago.getToken() != null) {
            return venta;
        }
        try {
            WebpayClient.Transaccion creada =
                    webpay.crear(pago.getOrden(), pago.getReferencia(), monto(venta), retorno);
            ventas.guardarToken(venta.getId(), creada.token(), creada.url());
            return leer(venta);
        } catch (RuntimeException e) {
            // Nadie alcanzó a pagar: sin el token no se puede abrir el formulario
            compras.cerrarSinPago(venta, EstadoPago.ANULADO);
            throw e;
        }
    }
    
    /** Vuelta normal desde Webpay, aprobada o rechazada. */
    public Venta confirmar(String token) {
        Venta venta = ventas.findByPagoToken(token).orElseThrow(PagoService::noExiste);
        // Al recargar la página se vuelve a llegar aquí. Y si ya venció, no confirmar hace que no se cobre
        if (!venta.esperaPago()) {
            return venta;
        }
        WebpayClient.Resultado resultado;
        try {
            resultado = webpay.confirmar(token);
        } catch (RestClientException e) {
            log.warn("No se supo si se confirmó el pago de la venta {}", venta.getId(), e);
            return revisarSinFallar(venta, null);
        }
        return aplicar(venta, resultado, EstadoPago.RECHAZADO);
    }
    
    /** Vuelta desde Webpay sin pagar: la persona lo anuló, o venció el formulario y llega solo la referencia. */
    public Venta volverSinPagar(String token, String referencia) {
        Venta venta = (token != null ? ventas.findByPagoToken(token) : ventas.findByPagoReferencia(referencia))
                .orElseThrow(PagoService::noExiste);
        return revisarSinFallar(venta, token != null ? EstadoPago.ANULADO : EstadoPago.VENCIDO);
    }
    
    /** La persona cerró Webpay y prefiere no pagar. Falla con RestClientException si Transbank no responde. */
    public Venta abandonar(Long id, Long idUsuario) {
        Venta venta = ventas.findById(id)
                .filter(v -> idUsuario.equals(v.getIdUsuario()))
                .orElseThrow(PagoService::noExiste);
        return revisar(venta, EstadoPago.ANULADO);
    }
    
    /** Datos para enviar a la persona al formulario de Webpay. */
    public Venta porReferencia(String referencia) {
        return ventas.findByPagoReferencia(referencia).orElseThrow(PagoService::noExiste);
    }
    
    /** Cierra los pagos que nadie terminó y reintenta las devoluciones que fallaron. */
    @Scheduled(fixedDelayString = "${webpay.revision}", initialDelayString = "${webpay.revision}")
    public void revisarPendientes() {
        ventas.findByEstadoAndFechaVentaBefore(Venta.POR_PAGAR, horario.ahora().minus(PLAZO))
                .forEach(venta -> revisarSinFallar(venta, EstadoPago.VENCIDO));
        ventas.findByPagoEstado(EstadoPago.POR_DEVOLVER).forEach(this::devolver);
    }
    
    /** Devuelve el dinero de un pedido cancelado. Si no se puede ahora, queda para {@link #revisarPendientes}. */
    public Venta devolver(Venta venta) {
        Pago pago = venta.getPago();
        if (pago == null || pago.getEstado() != EstadoPago.POR_DEVOLVER) {
            return venta;
        }
        try {
            // Primero se pregunta: un intento anterior pudo resultar aunque no llegara la respuesta
            if (webpay.consultar(pago.getToken()).devuelto() || webpay.devolver(pago.getToken(), monto(venta))) {
                ventas.cambiarPago(venta.getId(), EstadoPago.POR_DEVOLVER, EstadoPago.DEVUELTO);
            } else {
                log.error("Transbank no aceptó devolver el pago de la venta {}", venta.getId());
            }
        } catch (RestClientException e) {
            log.error("No se pudo devolver el pago de la venta {}. Se reintentará", venta.getId(), e);
        }
        return leer(venta);
    }
    
    private Venta revisarSinFallar(Venta venta, EstadoPago siNoPago) {
        try {
            return revisar(venta, siNoPago);
        } catch (RestClientException e) {
            log.warn("No se pudo consultar el pago de la venta {}. Se reintentará", venta.getId(), e);
            return leer(venta);
        }
    }
    
    /** Pregunta a Transbank en qué quedó. Sin {@code siNoPago}, un pago sin terminar sigue esperando. */
    private Venta revisar(Venta venta, EstadoPago siNoPago) {
        if (!venta.esperaPago()) {
            return venta;
        }
        if (venta.getPago().getToken() == null) {
            // El servicio se detuvo antes de recibir el token, así que nadie pudo pagar
            return siNoPago == null ? venta : compras.cerrarSinPago(venta, siNoPago);
        }
        return aplicar(venta, webpay.consultar(venta.getPago().getToken()), siNoPago);
    }
    
    private Venta aplicar(Venta venta, WebpayClient.Resultado resultado, EstadoPago siNoPago) {
        if (!resultado.aprobado()) {
            EstadoPago cierre = resultado.rechazado() ? EstadoPago.RECHAZADO : siNoPago;
            return cierre == null ? venta : compras.cerrarSinPago(venta, cierre);
        }
        boolean coincide = venta.getPago().getOrden().equals(resultado.orden())
                && resultado.monto() != null && Math.round(resultado.monto()) == monto(venta);
        if (!coincide) {
            log.error("El pago de la venta {} no coincide con lo cobrado: {}", venta.getId(), resultado);
            compras.cerrarSinPago(venta, EstadoPago.ANULADO);
        } else if (ventas.recibirPagada(
                venta.getId(), resultado.ultimosDigitos(), resultado.autorizacion(), horario.ahora()) == 1) {
            return leer(venta);
        }
        // Se cerró justo mientras se pagaba, y el stock ya no está reservado: se devuelve el dinero
        if (ventas.devolverSinPedido(venta.getId()) == 1) {
            return devolver(leer(venta));
        }
        return leer(venta);
    }
    
    private Venta leer(Venta venta) {
        return ventas.findById(venta.getId()).orElseThrow(PagoService::noExiste);
    }
    
    // Los precios son en pesos, sin decimales
    private static long monto(Venta venta) {
        return Math.round(venta.getTotal());
    }
    
    private static NoSuchElementException noExiste() {
        return new NoSuchElementException("Pago no encontrado");
    }
}
