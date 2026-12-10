package com.duoc.aquasample_api.controller;

import com.duoc.aquasample_api.dto.RecuperarRequest;
import com.duoc.aquasample_api.dto.RegistroCuentaRequest;
import com.duoc.aquasample_api.dto.RegistroResponse;
import com.duoc.aquasample_api.dto.RestablecerRequest;
import com.duoc.aquasample_api.service.CuentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Cuenta", description = "Crear cuenta y recuperar la contraseña (no requieren token)")
public class CuentaController {

    private static final String SIN_INSFORGE = "No se pudo contactar a Insforge. Intenta de nuevo en un momento.";

    private final CuentaService cuentas;

    public CuentaController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping("/registro")
    @Operation(summary = "Crear cuenta", description = "La cuenta nueva queda con rol Operador; el Administrador puede cambiarlo.")
    public ResponseEntity<?> registrar(@Valid @RequestBody RegistroCuentaRequest request) {
        CuentaService.ResultadoRegistro resultado =
                cuentas.registrar(request.getNombre(), request.getCorreo(), request.getContrasena());
        return switch (resultado.estado()) {
            case CREADA -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(new RegistroResponse("Cuenta creada. Ya puedes iniciar sesión.", false));
            case VERIFICAR_CORREO -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(new RegistroResponse("Cuenta creada. Confirma tu correo antes de iniciar sesión.", true));
            case YA_EXISTE -> ResponseEntity.status(HttpStatus.CONFLICT).body("Ya existe una cuenta con ese correo");
            case CORREO_INVALIDO -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body(resultado.detalle());
            case RECHAZADA -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Insforge rechazó los datos. Revisa el correo y usa una contraseña de al menos 8 caracteres.");
            case NO_DISPONIBLE -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(SIN_INSFORGE);
        };
    }

    @PostMapping("/recuperar")
    @Operation(summary = "Enviar código de recuperación", description = "Por seguridad la respuesta es la misma exista o no la cuenta.")
    public ResponseEntity<?> recuperar(@Valid @RequestBody RecuperarRequest request) {
        if (!cuentas.enviarCodigo(request.getCorreo())) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(SIN_INSFORGE);
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body("Si el correo tiene una cuenta, te llegará un código de 6 dígitos.");
    }

    @PostMapping("/restablecer")
    @Operation(summary = "Cambiar la contraseña con el código del correo")
    public ResponseEntity<?> restablecer(@Valid @RequestBody RestablecerRequest request) {
        return switch (cuentas.restablecer(request.getCorreo(), request.getCodigo(), request.getContrasenaNueva())) {
            case CAMBIADA -> ResponseEntity.status(HttpStatus.OK).body("Contraseña actualizada. Ya puedes iniciar sesión.");
            case CODIGO_INVALIDO -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("El código no es válido o ya venció");
            case RECHAZADA -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Insforge rechazó la contraseña nueva. Usa al menos 8 caracteres.");
            case NO_DISPONIBLE -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(SIN_INSFORGE);
        };
    }
}
