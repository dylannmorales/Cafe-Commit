package com.koffelin.producto.controller;

import com.koffelin.producto.entity.Foto;
import com.koffelin.producto.service.FotoService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Map;

/** Subir es solo para administradores (SesionInterceptor); ver las fotos es público, como el menú. */
@RestController
@RequestMapping("/api/productos/fotos")
public class FotoController {
    
    private final FotoService fotoService;
    
    public FotoController(FotoService fotoService) {
        this.fotoService = fotoService;
    }
    
    @PostMapping(consumes = MediaType.IMAGE_JPEG_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> subir(InputStream cuerpo) throws IOException {
        // Un byte más que el máximo basta para saber que se pasó, sin leer el resto
        return Map.of("imagenUri", fotoService.guardar(cuerpo.readNBytes(Foto.TAMANO_MAXIMO + 1)));
    }
    
    /** Una foto nunca cambia, porque reemplazarla crea otra con otro id. Por eso se puede guardar en caché. */
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> ver(@PathVariable String id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(fotoService.obtener(id));
    }
}
