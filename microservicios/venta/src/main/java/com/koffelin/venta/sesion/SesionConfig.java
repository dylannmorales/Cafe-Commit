package com.koffelin.venta.sesion;

import com.koffelin.venta.pago.Pago;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class SesionConfig implements WebMvcConfigurer {
    
    private final SesionInterceptor sesionInterceptor;
    
    public SesionConfig(SesionInterceptor sesionInterceptor) {
        this.sesionInterceptor = sesionInterceptor;
    }
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(sesionInterceptor)
                .addPathPatterns("/api/**")
                // El carrito se arma sin iniciar sesión, y muestra a qué hora se puede retirar
                .excludePathPatterns("/api/ventas/horas")
                // Se abren en el navegador, que no tiene la sesión de la app
                .excludePathPatterns(Pago.RUTA + "/**");
    }
}
