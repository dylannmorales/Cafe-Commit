package com.koffelin.usuarios.config;

import com.koffelin.usuarios.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al iniciar, hace administradora a la cuenta de ADMIN_EMAIL. Solo a una ya registrada: si se
 * hiciera al registrarse, cualquiera podría usar ese correo antes que su dueño. Y solo si no hay otra:
 * después los roles se cambian en la app, y un reinicio no debe devolver el permiso a quien se le quitó.
 */
@Component
public class AdministradorInicial implements ApplicationRunner {
    
    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);
    
    private final UsuarioService usuarioService;
    private final String email;
    
    public AdministradorInicial(UsuarioService usuarioService, @Value("${admin.email}") String email) {
        this.usuarioService = usuarioService;
        this.email = email.trim();
    }
    
    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || usuarioService.hayAdministrador()) {
            return;
        }
        if (!usuarioService.hacerAdministrador(email)) {
            log.warn("ADMIN_EMAIL no corresponde a una cuenta registrada. Regístrala en la app y reinicia el servicio");
        }
    }
}
