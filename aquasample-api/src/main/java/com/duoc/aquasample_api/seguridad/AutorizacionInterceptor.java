package com.duoc.aquasample_api.seguridad;

import com.duoc.aquasample_api.model.Usuario;
import com.duoc.aquasample_api.service.AutenticacionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Antes de cada petición a /api/**: exige un token de sesión válido (401 si
 * falta o expiró) y revisa que el rol pueda hacer esa acción (403 si no).
 */
public class AutorizacionInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_USUARIO = "usuarioAutenticado";

    private final AutenticacionService autenticacion;

    public AutorizacionInterceptor(AutenticacionService autenticacion) {
        this.autenticacion = autenticacion;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String token = tokenDe(request);
        if (token == null) {
            return rechazar(response, HttpStatus.UNAUTHORIZED, "Inicia sesión: falta el token (Authorization: Bearer ...)");
        }
        Optional<Usuario> usuario = autenticacion.usuarioDeToken(token);
        if (usuario.isEmpty()) {
            return rechazar(response, HttpStatus.UNAUTHORIZED, "Sesión inválida o expirada. Inicia sesión de nuevo.");
        }
        if (!ReglasAcceso.permitido(request.getMethod(), request.getRequestURI(), usuario.get().getRol())) {
            return rechazar(response, HttpStatus.FORBIDDEN, "Tu rol (" + usuario.get().getRol() + ") no permite esta acción");
        }
        request.setAttribute(ATRIBUTO_USUARIO, usuario.get());
        return true;
    }

    /** El token de "Authorization: Bearer token", o null si no viene. */
    public static String tokenDe(HttpServletRequest request) {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            return null;
        }
        String token = cabecera.substring("Bearer ".length()).trim();
        return token.isEmpty() ? null : token;
    }

    private static boolean rechazar(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
        response.setStatus(estado.value());
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(mensaje);
        return false;
    }
}
