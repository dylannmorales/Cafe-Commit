package com.koffelin.producto;

import com.jayway.jsonpath.JsonPath;
import com.koffelin.producto.entity.Foto;
import com.koffelin.producto.repository.FotoRepository;
import com.koffelin.producto.service.FotoService;
import com.koffelin.producto.sesion.SesionClient;
import com.koffelin.producto.sesion.SesionClient.UsuarioSesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Recorre el camino completo de una foto con la base H2: subirla, usarla, cambiarla y borrarla. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FotosTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private FotoRepository fotos;

    @MockBean
    private SesionClient sesiones;

    @BeforeEach
    void cuentas() {
        when(sesiones.usuario("Bearer jefa")).thenReturn(Optional.of(new UsuarioSesion(1L, "ADMIN")));
        when(sesiones.usuario("Bearer ana")).thenReturn(Optional.of(new UsuarioSesion(7L, "CLIENTE")));
    }

    private static byte[] jpeg(int bytes) {
        byte[] foto = new byte[bytes];
        Arrays.fill(foto, (byte) 7);
        foto[0] = (byte) 0xFF;
        foto[1] = (byte) 0xD8;
        foto[2] = (byte) 0xFF;
        return foto;
    }

    private ResultActions subir(String sesion, byte[] foto) throws Exception {
        return mvc.perform(post("/api/productos/fotos").header("Authorization", sesion)
                .contentType(MediaType.IMAGE_JPEG).content(foto));
    }

    private String subida() throws Exception {
        String json = subir("Bearer jefa", jpeg(500)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.imagenUri");
    }

    private static String producto(String imagenUri) {
        return "{\"nombre\":\"Mokaccino\",\"precio\":3200,\"idCategoria\":1,\"stock\":5,\"imagenUri\":\"" + imagenUri + "\"}";
    }

    private int crear(String imagenUri) throws Exception {
        String json = mvc.perform(post("/api/productos").header("Authorization", "Bearer jefa")
                        .contentType(MediaType.APPLICATION_JSON).content(producto(imagenUri)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    @Test
    @DisplayName("Lo que sube el administrador lo ve cualquiera, sin sesión y sin cambios")
    void laVenTodos() throws Exception {
        String ruta = subida();
        int id = crear(ruta);

        mvc.perform(get("/api/productos/" + id)).andExpect(jsonPath("$.imagenUri").value(ruta));
        mvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(jpeg(500)));
    }

    @Test
    @DisplayName("Solo un administrador sube fotos")
    void permisos() throws Exception {
        subir("Bearer ana", jpeg(500)).andExpect(status().isForbidden());
        subir("", jpeg(500)).andExpect(status().isUnauthorized());
        assertThat(fotos.count()).isZero();
    }

    @Test
    @DisplayName("Se rechaza lo que no es JPEG o pesa más de 2 MB, con un mensaje para mostrar")
    void rechazos() throws Exception {
        subir("Bearer jefa", "<html>".getBytes()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La foto debe ser una imagen JPEG"));
        subir("Bearer jefa", jpeg(Foto.TAMANO_MAXIMO + 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La foto no puede pesar más de 2 MB"));
        subir("Bearer jefa", jpeg(Foto.TAMANO_MAXIMO)).andExpect(status().isCreated());
        mvc.perform(get("/api/productos/fotos/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Cambiar la foto o eliminar el producto borra la anterior")
    void noQuedanFotosSobrantes() throws Exception {
        String primera = subida();
        int id = crear(primera);
        String segunda = subida();

        mvc.perform(put("/api/productos/" + id).header("Authorization", "Bearer jefa")
                        .contentType(MediaType.APPLICATION_JSON).content(producto(segunda)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imagenUri").value(segunda));
        mvc.perform(get(primera)).andExpect(status().isNotFound());
        mvc.perform(get(segunda)).andExpect(status().isOk());

        mvc.perform(delete("/api/productos/" + id).header("Authorization", "Bearer jefa"))
                .andExpect(status().isNoContent());
        mvc.perform(get(segunda)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("La ruta de un teléfono se descarta, y una foto que no existe se rechaza")
    void rutasQueNoSirven() throws Exception {
        int id = crear("content://media/picker/0/1000");
        mvc.perform(get("/api/productos/" + id)).andExpect(jsonPath("$.imagenUri").value(nullValue()));

        mvc.perform(post("/api/productos").header("Authorization", "Bearer jefa")
                        .contentType(MediaType.APPLICATION_JSON).content(producto(FotoService.RUTA + "borrada")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("La limpieza borra las fotos antiguas sin producto y conserva las que se usan")
    void limpieza() throws Exception {
        String usada = subida();
        crear(usada);
        String abandonada = subida();

        assertThat(fotos.borrarSinUso(LocalDateTime.now().minusDays(1), FotoService.RUTA)).isZero();
        assertThat(fotos.borrarSinUso(LocalDateTime.now().plusMinutes(1), FotoService.RUTA)).isEqualTo(1);
        assertThat(fotos.existsById(usada.substring(FotoService.RUTA.length()))).isTrue();
        assertThat(abandonada).isNotEqualTo(usada);
    }
}
