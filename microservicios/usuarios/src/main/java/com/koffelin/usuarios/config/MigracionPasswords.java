package com.koffelin.usuarios.config;

import com.koffelin.usuarios.service.UsuarioService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Al iniciar, cifra las contraseñas que versiones anteriores guardaron como texto. */
@Component
public class MigracionPasswords implements ApplicationRunner {
    
    private final UsuarioService usuarioService;
    
    public MigracionPasswords(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }
    
    @Override
    public void run(ApplicationArguments args) {
        usuarioService.cifrarPasswordsAntiguas();
    }
}
