package com.duoc.aquasample_api.config;

import com.duoc.aquasample_api.seguridad.AutorizacionInterceptor;
import com.duoc.aquasample_api.service.AutenticacionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Activa la autorización en /api/**. AUTH_HABILITADA=false la apaga (solo para pruebas). */
@Configuration
@ConditionalOnProperty(name = "aquasample.auth.habilitada", havingValue = "true", matchIfMissing = true)
public class WebConfig implements WebMvcConfigurer {

    private final AutenticacionService autenticacion;

    public WebConfig(AutenticacionService autenticacion) {
        this.autenticacion = autenticacion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AutorizacionInterceptor(autenticacion))
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/registro", "/api/auth/recuperar", "/api/auth/restablecer");
    }
}
