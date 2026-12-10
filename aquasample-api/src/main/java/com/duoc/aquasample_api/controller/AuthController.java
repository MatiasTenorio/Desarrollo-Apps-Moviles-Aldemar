package com.duoc.aquasample_api.controller;

import com.duoc.aquasample_api.dto.LoginRequest;
import com.duoc.aquasample_api.seguridad.AutorizacionInterceptor;
import com.duoc.aquasample_api.service.AutenticacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Sesión", description = "Login con la cuenta de Insforge. El token se usa en el botón Authorize")
public class AuthController {

    private final AutenticacionService autenticacion;

    public AuthController(AutenticacionService autenticacion) {
        this.autenticacion = autenticacion;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Devuelve el token, nombre y rol. Copia el token en Authorize para usar el resto de la API.")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        AutenticacionService.Resultado resultado = autenticacion.iniciarSesion(request.getCorreo(), request.getContrasena());
        return switch (resultado.estado()) {
            case OK -> ResponseEntity.status(HttpStatus.OK).body(resultado.sesion());
            case CREDENCIALES_INVALIDAS -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Correo o contraseña incorrectos");
            case CORREO_SIN_VERIFICAR -> ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Primero confirma tu correo: abre el mensaje de verificación que te llegó.");
            case INSFORGE_NO_DISPONIBLE -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("No se pudo verificar con Insforge. Revisa INSFORGE_URL y la conexión a internet.");
        };
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión", description = "El token deja de servir.")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        autenticacion.cerrarSesion(AutorizacionInterceptor.tokenDe(request));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
