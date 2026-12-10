package com.duoc.aquasample_api.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.aquasample_api.model.Rol;
import org.junit.jupiter.api.Test;

class ReglasAccesoTest {

    @Test
    void todosLosRolesPuedenLeer() {
        for (Rol rol : Rol.values()) {
            assertThat(ReglasAcceso.permitido("GET", "/api/muestras", rol)).isTrue();
            assertThat(ReglasAcceso.permitido("GET", "/api/usuarios", rol)).isTrue();
        }
    }

    @Test
    void operadorYSupervisorCreanEditanYSubenFotos() {
        assertThat(ReglasAcceso.permitido("POST", "/api/muestras", Rol.OPERADOR)).isTrue();
        assertThat(ReglasAcceso.permitido("PUT", "/api/muestras/3", Rol.OPERADOR)).isTrue();
        assertThat(ReglasAcceso.permitido("PUT", "/api/muestras/u1/foto", Rol.OPERADOR)).isTrue();
        assertThat(ReglasAcceso.permitido("POST", "/api/muestras", Rol.SUPERVISOR)).isTrue();
        assertThat(ReglasAcceso.permitido("POST", "/api/muestras", Rol.ANALISTA)).isFalse();
        assertThat(ReglasAcceso.permitido("PUT", "/api/muestras/3", Rol.ADMINISTRADOR)).isFalse();
    }

    @Test
    void soloElSupervisorCambiaElEstado() {
        assertThat(ReglasAcceso.permitido("PATCH", "/api/muestras/3/estado", Rol.SUPERVISOR)).isTrue();
        assertThat(ReglasAcceso.permitido("PATCH", "/api/muestras/3/estado", Rol.OPERADOR)).isFalse();
        assertThat(ReglasAcceso.permitido("PATCH", "/api/muestras/3/estado", Rol.ADMINISTRADOR)).isFalse();
    }

    @Test
    void soloElAdministradorEliminaMuestrasYGestionaUsuarios() {
        assertThat(ReglasAcceso.permitido("DELETE", "/api/muestras/3", Rol.ADMINISTRADOR)).isTrue();
        assertThat(ReglasAcceso.permitido("DELETE", "/api/muestras/3", Rol.OPERADOR)).isFalse();
        assertThat(ReglasAcceso.permitido("POST", "/api/usuarios/alta", Rol.ADMINISTRADOR)).isTrue();
        assertThat(ReglasAcceso.permitido("POST", "/api/usuarios/alta", Rol.ANALISTA)).isFalse();
        assertThat(ReglasAcceso.permitido("PATCH", "/api/usuarios/2", Rol.OPERADOR)).isFalse();
        assertThat(ReglasAcceso.permitido("DELETE", "/api/usuarios/2", Rol.ADMINISTRADOR)).isTrue();
    }

    @Test
    void registrarElPropioAccesoLoPuedeHacerCualquiera() {
        assertThat(ReglasAcceso.permitido("POST", "/api/usuarios", Rol.ANALISTA)).isTrue();
    }

    @Test
    void sinRolNadaYOtrasRutasQuedanAbiertasConSesion() {
        assertThat(ReglasAcceso.permitido("GET", "/api/muestras", null)).isFalse();
        assertThat(ReglasAcceso.permitido("POST", "/api/auth/logout", Rol.ANALISTA)).isTrue();
    }
}
