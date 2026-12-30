package com.koffelin.producto.sesion;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class AccesoInternoTest {
    
    @Test
    void conClaveNoBastaConSerLocal() {
        AccesoInterno acceso = new AccesoInterno("secreta");
        MockHttpServletRequest request = new MockHttpServletRequest();
        
        assertThat(acceso.permite(request)).isFalse();
        
        request.addHeader(AccesoInterno.CABECERA, "secreta");
        request.setRemoteAddr("10.0.0.5");
        assertThat(acceso.permite(request)).isTrue();
    }
    
    @Test
    void rechazaUnaClaveIncorrecta() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AccesoInterno.CABECERA, "otra");
        
        assertThat(new AccesoInterno("secreta").permite(request)).isFalse();
    }
}
