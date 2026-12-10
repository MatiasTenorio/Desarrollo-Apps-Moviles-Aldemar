package com.duoc.aquasample_api.config;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Registro de cuentas y recuperación de contraseña con los endpoints públicos
 * de Insforge. Las contraseñas no pasan por la base de datos del backend.
 */
@Component
public class InsforgeCuentas {

    public enum Registro { CREADA, CREADA_VERIFICAR_CORREO, YA_EXISTE, RECHAZADA, NO_DISPONIBLE }

    public enum Restablecer { CAMBIADA, CODIGO_INVALIDO, RECHAZADA, NO_DISPONIBLE }

    private final RestClient cliente;

    @Autowired
    public InsforgeCuentas(@Value("${insforge.url:}") String url, @Value("${insforge.anon-key:}") String anonKey) {
        this(RestClient.builder(), url, anonKey);
    }

    InsforgeCuentas(RestClient.Builder builder, String url, String anonKey) {
        if (url == null || url.isBlank()) {
            this.cliente = null;
            return;
        }
        builder.baseUrl(url.trim().replaceAll("/+$", ""));
        if (anonKey != null && !anonKey.isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + anonKey.trim());
        }
        this.cliente = builder.build();
    }

    /** POST /api/auth/users. Si Insforge exige verificar el correo, lo avisa en la respuesta. */
    public Registro registrar(String correo, String contrasena, String nombre) {
        if (cliente == null) {
            return Registro.NO_DISPONIBLE;
        }
        try {
            return cliente.post()
                    .uri("/api/auth/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", correo, "password", contrasena, "name", nombre))
                    .exchange((pedido, respuesta) -> {
                        int codigo = respuesta.getStatusCode().value();
                        if (codigo >= 200 && codigo < 300) {
                            Map<?, ?> cuerpo = respuesta.bodyTo(Map.class);
                            boolean verificar = cuerpo != null && Boolean.TRUE.equals(cuerpo.get("requireEmailVerification"));
                            return verificar ? Registro.CREADA_VERIFICAR_CORREO : Registro.CREADA;
                        }
                        if (codigo == 409) {
                            return Registro.YA_EXISTE;
                        }
                        return codigo < 500 ? Registro.RECHAZADA : Registro.NO_DISPONIBLE;
                    });
        } catch (RestClientException e) {
            return Registro.NO_DISPONIBLE;
        }
    }

    /** Pide a Insforge que envíe el código. Insforge no revela si el correo existe. */
    public boolean enviarCodigoRecuperacion(String correo) {
        if (cliente == null) {
            return false;
        }
        try {
            int codigo = post("/api/auth/email/send-reset-password", Map.of("email", correo));
            return codigo < 500;
        } catch (RestClientException e) {
            return false;
        }
    }

    /** Cambia el código de 6 dígitos por un token y con él fija la contraseña nueva. */
    public Restablecer restablecer(String correo, String codigo, String nueva) {
        if (cliente == null) {
            return Restablecer.NO_DISPONIBLE;
        }
        try {
            Object token = cliente.post()
                    .uri("/api/auth/email/exchange-reset-password-token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", correo, "code", codigo))
                    .exchange((pedido, respuesta) -> {
                        int estado = respuesta.getStatusCode().value();
                        if (estado >= 200 && estado < 300) {
                            Map<?, ?> cuerpo = respuesta.bodyTo(Map.class);
                            return cuerpo == null ? null : cuerpo.get("token");
                        }
                        return estado < 500 ? Restablecer.CODIGO_INVALIDO : Restablecer.NO_DISPONIBLE;
                    });
            if (token instanceof Restablecer resultado) {
                return resultado;
            }
            if (token == null) {
                return Restablecer.CODIGO_INVALIDO;
            }
            int estado = post("/api/auth/email/reset-password", Map.of("newPassword", nueva, "otp", token.toString()));
            if (estado >= 200 && estado < 300) {
                return Restablecer.CAMBIADA;
            }
            return estado < 500 ? Restablecer.RECHAZADA : Restablecer.NO_DISPONIBLE;
        } catch (RestClientException e) {
            return Restablecer.NO_DISPONIBLE;
        }
    }

    private int post(String ruta, Map<String, String> cuerpo) {
        return cliente.post()
                .uri(ruta)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .exchange((pedido, respuesta) -> respuesta.getStatusCode().value());
    }
}
