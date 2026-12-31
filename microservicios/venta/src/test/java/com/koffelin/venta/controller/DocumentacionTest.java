package com.koffelin.venta.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.koffelin.venta.controller.VentaController.CambioEstado;
import com.koffelin.venta.controller.VentaController.HorasDisponibles;
import com.koffelin.venta.controller.VentaController.VentaRequest;
import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.EstadoPago;
import com.koffelin.venta.pago.Pago;
import com.koffelin.venta.pago.PagoService;
import com.koffelin.venta.pago.WebpayClient;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.service.CompraService;
import com.koffelin.venta.service.Entrega;
import com.koffelin.venta.service.Estado;
import com.koffelin.venta.service.Horario;
import com.koffelin.venta.service.Opcion;
import com.koffelin.venta.service.VentaService;
import com.koffelin.venta.sesion.SesionInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Falla si una ruta o un dato cambia en el servicio y no en docs/api/openapi.yaml. */
@WebMvcTest
@SuppressWarnings("unchecked")
class DocumentacionTest {
    
    private static final String RUTAS = "/api/ventas";
    
    @Autowired
    private RequestMappingHandlerMapping rutas;
    
    @Autowired
    private ObjectMapper json;
    
    @MockBean
    private VentaService ventaService;
    
    @MockBean
    private CompraService compraService;
    
    @MockBean
    private Horario horario;
    
    @MockBean
    private PagoService pagoService;
    
    @MockBean
    private WebpayClient webpay;
    
    @MockBean
    private SesionInterceptor sesionInterceptor;
    
    private final Map<String, Map<String, Object>> documentacion;
    
    DocumentacionTest() throws IOException {
        // El archivo reutiliza bloques, y por defecto se admiten solo 50
        LoaderOptions opciones = new LoaderOptions();
        opciones.setMaxAliasesForCollections(500);
        documentacion = new Yaml(opciones).load(Files.readString(Path.of("../../docs/api/openapi.yaml")));
    }
    
    @Test
    void documentaTodasLasRutasYNingunaDeMas() {
        Set<String> delServicio = new TreeSet<>();
        rutas.getHandlerMethods().keySet().forEach(ruta -> ruta.getPatternValues().stream()
                .filter(patron -> patron.startsWith(RUTAS))
                .forEach(patron -> ruta.getMethodsCondition().getMethods()
                        .forEach(metodo -> delServicio.add(metodo + " " + patron))));
        
        Set<String> documentadas = new TreeSet<>();
        documentacion.get("paths").forEach((ruta, operaciones) -> ((Map<?, ?>) operaciones).keySet().stream()
                .map(clave -> clave.toString().toUpperCase())
                .filter(clave -> ruta.startsWith(RUTAS) && Set.of("GET", "POST", "PUT", "DELETE").contains(clave))
                .forEach(metodo -> documentadas.add(metodo + " " + ruta)));
        
        assertEquals(delServicio, documentadas);
    }
    
    @Test
    void documentaLosMismosDatos() {
        assertEquals(respuesta(new Venta()), campos("Venta"));
        assertEquals(respuesta(new DetalleVenta()), campos("DetalleVenta"));
        assertEquals(peticion(HorasDisponibles.class), campos("HorasDisponibles"));
        assertEquals(peticion(VentaRequest.class), campos("VentaRequest"));
        assertEquals(peticion(LineaCompra.class), campos("LineaCompra"));
        assertEquals(peticion(Entrega.class), campos("Entrega"));
        assertEquals(peticion(CambioEstado.class), campos("CambioEstado"));
        // Los campos sin valor no se envían, así que se toman de la clase
        assertEquals(json.getSerializationConfig().introspect(json.constructType(Pago.class)).findProperties().stream()
                .map(BeanPropertyDefinition::getName).collect(Collectors.toCollection(TreeSet::new)), campos("Pago"));
        assertEquals(Arrays.stream(EstadoPago.values()).map(Enum::name).toList(),
                ((Map<String, Map<String, Object>>) esquema("Pago").get("properties")).get("estado").get("enum"));
        mismosCodigos(Estado.values(), "Estado");
        mismosCodigos(Opcion.values(), "Opcion");
    }
    
    /** Los campos tal como salen en el JSON. */
    private Set<String> respuesta(Object objeto) {
        Set<String> campos = new TreeSet<>();
        json.valueToTree(objeto).fieldNames().forEachRemaining(campos::add);
        return campos;
    }
    
    /** Los campos que se reciben en el cuerpo de una petición. */
    private Set<String> peticion(Class<? extends Record> tipo) {
        return Arrays.stream(tipo.getRecordComponents())
                .map(RecordComponent::getName)
                .collect(Collectors.toCollection(TreeSet::new));
    }
    
    private Set<String> campos(String esquema) {
        return new TreeSet<>(((Map<String, Object>) esquema(esquema).get("properties")).keySet());
    }
    
    private void mismosCodigos(Enum<?>[] codigos, String esquema) {
        assertEquals(Arrays.stream(codigos).map(Enum::name).toList(), esquema(esquema).get("enum"));
    }
    
    private Map<String, Object> esquema(String nombre) {
        return ((Map<String, Map<String, Object>>) documentacion.get("components").get("schemas")).get(nombre);
    }
}
