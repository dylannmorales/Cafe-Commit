package com.koffelin.venta.pago;

import com.koffelin.venta.entity.Venta;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;

/**
 * Páginas que se abren en el navegador del teléfono, antes y después de Webpay. No exigen sesión, porque el
 * navegador no la tiene: por eso no muestran datos del pedido y se llega a ellas con un código al azar.
 */
@RestController
@RequestMapping(Pago.RUTA)
public class PagoController {
    
    /** Dirección que abre la app. No lleva datos: la app le pregunta al servidor cómo quedó el pago. */
    private static final String ABRIR_APP = "cafecommit://pago";
    
    private final PagoService pagos;
    
    public PagoController(PagoService pagos) {
        this.pagos = pagos;
    }
    
    /** Webpay recibe el token por POST, y una app solo puede abrir direcciones: esta página hace el envío. */
    @GetMapping("/{referencia}")
    public ResponseEntity<String> irAWebpay(@PathVariable String referencia) {
        Venta venta = pagos.porReferencia(referencia);
        if (venta.getPago().getPagina() == null) {
            return resultado(venta);
        }
        return pagina(HttpStatus.OK, "Abriendo Webpay", """
                <form method="post" action="%s">
                <input type="hidden" name="token_ws" value="%s">
                <button>Continuar a Webpay</button>
                </form>
                <script>document.forms[0].submit()</script>
                """.formatted(
                HtmlUtils.htmlEscape(venta.getPago().getFormulario()), HtmlUtils.htmlEscape(venta.getPago().getToken())));
    }
    
    /**
     * Webpay vuelve por GET o por POST, según el caso. Solo {@code token_ws}: se pagó o se rechazó.
     * Con {@code TBK_TOKEN}: se anuló o hubo un error. Solo la sesión: venció el formulario.
     */
    @RequestMapping(path = "/retorno", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<String> volver(
            @RequestParam(name = "token_ws", required = false) String token,
            @RequestParam(name = "TBK_TOKEN", required = false) String tokenAnulado,
            @RequestParam(name = "TBK_ID_SESION", required = false) String referencia) {
        if (tokenAnulado != null || token == null) {
            if (tokenAnulado == null && referencia == null) {
                throw new NoSuchElementException("Pago no encontrado");
            }
            return resultado(pagos.volverSinPagar(tokenAnulado, referencia));
        }
        return resultado(pagos.confirmar(token));
    }
    
    /** Aquí lee una persona en su navegador, no la app. */
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> noExiste() {
        return pagina(HttpStatus.NOT_FOUND, "No encontramos este pago", volverALaApp());
    }
    
    private ResponseEntity<String> resultado(Venta venta) {
        String titulo = venta.esperaPago() ? "Estamos comprobando tu pago"
                : switch (venta.getPago().getEstado()) {
                    case PAGADO -> "Pago aprobado";
                    case RECHAZADO -> "El banco rechazó el pago";
                    case POR_DEVOLVER, DEVUELTO -> "El pago se devuelve a tu tarjeta";
                    default -> "No se hizo el pago";
                };
        return pagina(HttpStatus.OK, titulo, volverALaApp());
    }
    
    private static String volverALaApp() {
        // Algunos navegadores solo abren la app cuando la persona toca el botón
        return """
                <a href="%1$s">Volver a Café Commit</a>
                <script>location.href = "%1$s"</script>
                """.formatted(ABRIR_APP);
    }
    
    private static ResponseEntity<String> pagina(HttpStatus estado, String titulo, String contenido) {
        return ResponseEntity.status(estado)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .body("""
                        <!DOCTYPE html>
                        <html lang="es">
                        <head>
                        <meta charset="utf-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1">
                        <title>%1$s</title>
                        <style>
                        :root { color-scheme: light dark }
                        body { font: 1.1rem system-ui, sans-serif; max-width: 24rem; margin: 20vh auto; padding: 0 1.5rem; text-align: center }
                        a, button { display: block; width: 100%%; box-sizing: border-box; margin-top: 2rem; padding: 1rem; border: 0;
                          border-radius: .75rem; background: #9a4f22; color: #fff; font: inherit; font-weight: 600; text-decoration: none }
                        </style>
                        </head>
                        <body>
                        <h1>%1$s</h1>
                        %2$s</body>
                        </html>
                        """.formatted(titulo, contenido));
    }
}
