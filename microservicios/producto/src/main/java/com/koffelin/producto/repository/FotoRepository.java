package com.koffelin.producto.repository;

import com.koffelin.producto.entity.Foto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface FotoRepository extends JpaRepository<Foto, String> {
    
    /** Borra las fotos que se subieron pero que ningún producto llegó a usar. */
    @Modifying
    @Query("""
            delete from Foto f where f.fechaSubida < :limite
            and not exists (select p.id from Producto p where p.imagenUri = concat(:ruta, f.id))""")
    int borrarSinUso(LocalDateTime limite, String ruta);
}
