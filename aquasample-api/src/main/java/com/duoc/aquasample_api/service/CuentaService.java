package com.duoc.aquasample_api.service;

import com.duoc.aquasample_api.config.InsforgeCuentas;
import com.duoc.aquasample_api.config.InsforgeCuentas.Registro;
import com.duoc.aquasample_api.config.InsforgeCuentas.Restablecer;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Crear cuenta y recuperar contraseña. Las cuentas nuevas parten como OPERADOR. */
@Service
public class CuentaService {

    public enum Estado { CREADA, VERIFICAR_CORREO, YA_EXISTE, CORREO_INVALIDO, RECHAZADA, NO_DISPONIBLE }

    public record ResultadoRegistro(Estado estado, String detalle) {
    }

    private final InsforgeCuentas insforge;
    private final UsuarioService usuarioService;

    public CuentaService(InsforgeCuentas insforge, UsuarioService usuarioService) {
        this.insforge = insforge;
        this.usuarioService = usuarioService;
    }

    public ResultadoRegistro registrar(String nombre, String correo, String contrasena) {
        String limpio = correo.trim().toLowerCase();
        Optional<String> problema = usuarioService.problemaConCorreo(limpio);
        if (problema.isPresent()) {
            return new ResultadoRegistro(Estado.CORREO_INVALIDO, problema.get());
        }
        Registro registro = insforge.registrar(limpio, contrasena, nombre.trim());
        return switch (registro) {
            case CREADA, CREADA_VERIFICAR_CORREO -> {
                usuarioService.registrarNuevo(limpio, nombre);
                yield new ResultadoRegistro(
                        registro == Registro.CREADA ? Estado.CREADA : Estado.VERIFICAR_CORREO, null);
            }
            case YA_EXISTE -> new ResultadoRegistro(Estado.YA_EXISTE, null);
            case RECHAZADA -> new ResultadoRegistro(Estado.RECHAZADA, null);
            case NO_DISPONIBLE -> new ResultadoRegistro(Estado.NO_DISPONIBLE, null);
        };
    }

    public boolean enviarCodigo(String correo) {
        return insforge.enviarCodigoRecuperacion(correo.trim().toLowerCase());
    }

    public Restablecer restablecer(String correo, String codigo, String nueva) {
        return insforge.restablecer(correo.trim().toLowerCase(), codigo.trim(), nueva);
    }
}
