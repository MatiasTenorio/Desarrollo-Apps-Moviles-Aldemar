package com.duoc.aquasample_api.seguridad;

import com.duoc.aquasample_api.model.Rol;

/**
 * Qué rol puede hacer qué en la API (las mismas reglas que aplica la app):
 * - Leer (GET): cualquier usuario con sesión.
 * - Crear, editar y subir fotos de muestras: Operador y Supervisor (el Supervisor corrige).
 * - Cambiar el estado de revisión (PATCH .../estado): Supervisor.
 * - Eliminar muestras y gestionar usuarios: Administrador.
 */
public final class ReglasAcceso {

    private ReglasAcceso() {
    }

    public static boolean permitido(String metodo, String ruta, Rol rol) {
        if (rol == null) {
            return false;
        }
        if ("GET".equals(metodo)) {
            return true;
        }
        if (ruta.startsWith("/api/muestras")) {
            if ("DELETE".equals(metodo)) {
                return rol == Rol.ADMINISTRADOR;
            }
            if (ruta.endsWith("/estado")) {
                return rol == Rol.SUPERVISOR;
            }
            return rol == Rol.OPERADOR || rol == Rol.SUPERVISOR;
        }
        if (ruta.startsWith("/api/usuarios")) {
            // POST /api/usuarios: registrar el propio acceso, lo puede hacer cualquiera.
            return ("POST".equals(metodo) && "/api/usuarios".equals(ruta)) || rol == Rol.ADMINISTRADOR;
        }
        return true;
    }
}
