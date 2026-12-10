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
 * Comprueba correo y contraseña contra Insforge (POST /api/auth/sessions).
 * Las contraseñas siguen viviendo solo en Insforge: el backend solo pregunta
 * si son correctas y descarta el token de Insforge; la API usa su propia sesión.
 */
@Component
public class InsforgeLogin {

    public enum Resultado {
        VALIDO,
        CREDENCIALES_INVALIDAS,
        CORREO_SIN_VERIFICAR,
        NO_DISPONIBLE
    }

    private final RestClient cliente;

    @Autowired
    public InsforgeLogin(@Value("${insforge.url:}") String url, @Value("${insforge.anon-key:}") String anonKey) {
        this(RestClient.builder(), url, anonKey);
    }

    InsforgeLogin(RestClient.Builder builder, String url, String anonKey) {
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

    public Resultado verificar(String correo, String contrasena) {
        if (cliente == null) {
            return Resultado.NO_DISPONIBLE;
        }
        try {
            int codigo = cliente.post()
                    .uri("/api/auth/sessions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", correo, "password", contrasena))
                    .exchange((pedido, respuesta) -> respuesta.getStatusCode().value());
            if (codigo >= 200 && codigo < 300) {
                return Resultado.VALIDO;
            }
            if (codigo == 403) {
                return Resultado.CORREO_SIN_VERIFICAR;
            }
            if (codigo >= 400 && codigo < 500) {
                return Resultado.CREDENCIALES_INVALIDAS;
            }
            return Resultado.NO_DISPONIBLE;
        } catch (RestClientException e) {
            return Resultado.NO_DISPONIBLE;
        }
    }
}
