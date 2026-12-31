package com.koffelin.venta.pago;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.koffelin.venta.sesion.Espera;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Webpay Plus, API REST 1.2 de Transbank: https://www.transbankdevelopers.cl/referencia/webpay
 * Todas las llamadas fallan con RestClientException si Transbank no responde o rechaza la petición.
 */
@Component
public class WebpayClient {
    
    private static final String TRANSACCIONES = "/rswebpaytransaction/api/webpay/v1.2/transactions";
    private static final String HOST_DE_PRUEBAS = "webpay3gint.transbank.cl";
    
    private final RestClient webpay;
    private final boolean prueba;
    
    public WebpayClient(
            @Value("${webpay.url}") String url,
            @Value("${webpay.comercio}") String comercio,
            @Value("${webpay.clave}") String clave) {
        this.prueba = url.contains(HOST_DE_PRUEBAS);
        this.webpay = RestClient.builder()
                .baseUrl(url + TRANSACCIONES)
                .requestFactory(Espera.limitada())
                .defaultHeader("Tbk-Api-Key-Id", comercio)
                .defaultHeader("Tbk-Api-Key-Secret", clave)
                .build();
    }
    
    /** Si es el ambiente de pruebas, donde no se cobra dinero. */
    public boolean esDePrueba() {
        return prueba;
    }
    
    /** {@code sesion} vuelve sin cambios cuando el formulario vence y Webpay no envía el token. */
    public Transaccion crear(String orden, String sesion, long monto, String retorno) {
        return webpay.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Solicitud(orden, sesion, monto, retorno))
                .retrieve()
                .body(Transaccion.class);
    }
    
    /** Cierra el pago. Sin este paso, Transbank no lo da por hecho. */
    public Resultado confirmar(String token) {
        return webpay.put().uri("/{token}", token)
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(Resultado.class);
    }
    
    public Resultado consultar(String token) {
        return webpay.get().uri("/{token}", token).retrieve().body(Resultado.class);
    }
    
    /** Devuelve el pago completo. Es falso si Transbank respondió, pero no lo aceptó. */
    public boolean devolver(String token, long monto) {
        Devolucion devolucion = webpay.post().uri("/{token}/refunds", token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Monto(monto))
                .retrieve()
                .body(Devolucion.class);
        // El mismo día se reversa; después se anula, y ahí el banco también puede decir que no
        return devolucion != null && ("REVERSED".equals(devolucion.tipo())
                || "NULLIFIED".equals(devolucion.tipo()) && Integer.valueOf(0).equals(devolucion.codigo()));
    }
    
    public record Transaccion(String token, String url) {
    }
    
    public record Resultado(
            @JsonProperty("status") String estado,
            @JsonProperty("response_code") Integer codigo,
            @JsonProperty("amount") Double monto,
            @JsonProperty("buy_order") String orden,
            @JsonProperty("authorization_code") String autorizacion,
            @JsonProperty("card_detail") Tarjeta tarjeta) {
        
        /** Transbank pide comprobar las dos cosas. */
        public boolean aprobado() {
            return "AUTHORIZED".equals(estado) && Integer.valueOf(0).equals(codigo);
        }
        
        public boolean devuelto() {
            return "REVERSED".equals(estado) || "NULLIFIED".equals(estado);
        }
        
        public boolean rechazado() {
            return "FAILED".equals(estado);
        }
        
        public String ultimosDigitos() {
            String numero = tarjeta == null ? null : tarjeta.numero();
            return numero == null || numero.length() <= 4 ? numero : numero.substring(numero.length() - 4);
        }
    }
    
    public record Tarjeta(@JsonProperty("card_number") String numero) {
    }
    
    private record Solicitud(
            @JsonProperty("buy_order") String orden,
            @JsonProperty("session_id") String sesion,
            @JsonProperty("amount") long monto,
            @JsonProperty("return_url") String retorno) {
    }
    
    private record Monto(@JsonProperty("amount") long monto) {
    }
    
    private record Devolucion(
            @JsonProperty("type") String tipo, @JsonProperty("response_code") Integer codigo) {
    }
}
