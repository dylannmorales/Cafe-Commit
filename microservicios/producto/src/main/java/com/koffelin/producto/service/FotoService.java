package com.koffelin.producto.service;

import com.koffelin.producto.entity.Foto;
import com.koffelin.producto.repository.FotoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

/** Guarda las fotos que elige el administrador, para que las vean todos los teléfonos. */
@Service
public class FotoService {
    
    /** Con esta ruta más el id, la app descarga la foto. Es lo que queda en Producto.imagenUri. */
    public static final String RUTA = "/api/productos/fotos/";
    
    private final FotoRepository fotoRepository;
    
    public FotoService(FotoRepository fotoRepository) {
        this.fotoRepository = fotoRepository;
    }
    
    /** Devuelve la ruta de la foto guardada. */
    @Transactional
    public String guardar(byte[] contenido) {
        if (contenido.length > Foto.TAMANO_MAXIMO) {
            throw new IllegalArgumentException("La foto no puede pesar más de 2 MB");
        }
        if (!esJpeg(contenido)) {
            throw new IllegalArgumentException("La foto debe ser una imagen JPEG");
        }
        // El margen de un día evita borrar la foto de un producto que otra persona está creando
        fotoRepository.borrarSinUso(LocalDateTime.now().minusDays(1), RUTA);
        return RUTA + fotoRepository.save(new Foto(contenido)).getId();
    }
    
    public byte[] obtener(String id) {
        return fotoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Foto no encontrada"))
                .getContenido();
    }
    
    /**
     * Las versiones anteriores de la app enviaban la ruta de la foto dentro del teléfono, que nadie más
     * puede abrir: se descarta. Una ruta del servidor debe apuntar a una foto que exista.
     */
    public String revisar(String ruta) {
        if (ruta == null || !ruta.startsWith(RUTA)) {
            return null;
        }
        if (!fotoRepository.existsById(ruta.substring(RUTA.length()))) {
            throw new IllegalArgumentException("La foto ya no está en el servidor. Elígela de nuevo");
        }
        return ruta;
    }
    
    public void borrar(String ruta) {
        if (ruta != null && ruta.startsWith(RUTA)) {
            fotoRepository.deleteById(ruta.substring(RUTA.length()));
        }
    }
    
    private boolean esJpeg(byte[] contenido) {
        return contenido.length > 3
                && (contenido[0] & 0xFF) == 0xFF && (contenido[1] & 0xFF) == 0xD8 && (contenido[2] & 0xFF) == 0xFF;
    }
}
