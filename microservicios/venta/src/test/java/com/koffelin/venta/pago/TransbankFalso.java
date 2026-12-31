package com.koffelin.venta.pago;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Responde como la API de Webpay Plus, para probar sin conexión. Guarda una sola transacción. */
class TransbankFalso {
    
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String RUTA = "/rswebpaytransaction/api/webpay/v1.2/transactions";
    
    final HttpServer servidor;
    final List<String> llamadas = new ArrayList<>();
    JsonNode solicitud;
    String token;
    String estado;
    boolean elBancoRechaza;
    boolean caido;
    /** Hace el trabajo, pero la respuesta no llega. */
    boolean pierdeLaRespuesta;
    /** Se ejecuta justo antes de confirmar, para simular algo que pasa a la vez. */
    Runnable alConfirmar;
    
    TransbankFalso() {
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        servidor.createContext(RUTA, this::responder);
        servidor.start();
    }
    
    String url() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }
    
    void reiniciar() {
        llamadas.clear();
        token = null;
        estado = null;
        elBancoRechaza = caido = pierdeLaRespuesta = false;
        alConfirmar = null;
    }
    
    private void responder(HttpExchange intercambio) throws IOException {
        String accion = intercambio.getRequestMethod() + intercambio.getRequestURI().getPath().substring(RUTA.length())
                .replace(token == null ? "-" : token, "{token}");
        llamadas.add(accion);
        if (caido) {
            enviar(intercambio, 503, "{}");
            return;
        }
        byte[] cuerpo = intercambio.getRequestBody().readAllBytes();
        String respuesta = switch (accion) {
            case "POST" -> {
                solicitud = JSON.readTree(cuerpo);
                token = "t".repeat(40) + System.nanoTime();
                estado = "INITIALIZED";
                yield "{\"token\":\"" + token + "\",\"url\":\"https://webpay.example/initTransaction\"}";
            }
            case "PUT/{token}" -> {
                if (alConfirmar != null) {
                    alConfirmar.run();
                }
                if (!"INITIALIZED".equals(estado)) {
                    yield null;
                }
                estado = elBancoRechaza ? "FAILED" : "AUTHORIZED";
                yield transaccion();
            }
            case "GET/{token}" -> transaccion();
            case "POST/{token}/refunds" -> {
                if (!"AUTHORIZED".equals(estado)) {
                    yield null;
                }
                estado = "REVERSED";
                yield "{\"type\":\"REVERSED\"}";
            }
            default -> null;
        };
        if (pierdeLaRespuesta && !accion.startsWith("GET")) {
            enviar(intercambio, 504, "{}");
        } else {
            enviar(intercambio, respuesta == null ? 422 : 200, respuesta == null ? "{\"error_message\":\"no\"}" : respuesta);
        }
    }
    
    private String transaccion() {
        String base = "{\"status\":\"" + estado + "\",\"amount\":" + solicitud.get("amount")
                + ",\"buy_order\":" + solicitud.get("buy_order");
        return estado.equals("INITIALIZED") ? base + "}"
                : base + ",\"vci\":\"TSY\",\"card_detail\":{\"card_number\":\"6623\"},\"authorization_code\":\"1213\","
                + "\"response_code\":" + (estado.equals("FAILED") ? -1 : 0) + "}";
    }
    
    private static void enviar(HttpExchange intercambio, int codigo, String cuerpo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "application/json");
        intercambio.sendResponseHeaders(codigo, bytes.length);
        intercambio.getResponseBody().write(bytes);
        intercambio.close();
    }
}
