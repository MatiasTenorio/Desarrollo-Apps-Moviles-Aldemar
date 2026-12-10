package com.duoc.aquasample_api.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.aquasample_api.model.Rol;
import com.duoc.aquasample_api.model.Usuario;
import com.duoc.aquasample_api.service.AutenticacionService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AutorizacionInterceptorTest {

    private final AutenticacionService autenticacion = mock(AutenticacionService.class);
    private final AutorizacionInterceptor interceptor = new AutorizacionInterceptor(autenticacion);
    private final MockHttpServletResponse respuesta = new MockHttpServletResponse();

    private MockHttpServletRequest pedido(String metodo, String ruta, String cabecera) {
        MockHttpServletRequest pedido = new MockHttpServletRequest(metodo, ruta);
        if (cabecera != null) {
            pedido.addHeader("Authorization", cabecera);
        }
        return pedido;
    }

    private Usuario usuario(Rol rol) {
        return new Usuario(1L, "u@test.cl", "U", rol, null, null);
    }

    @Test
    void sinTokenResponde401() throws Exception {
        assertThat(interceptor.preHandle(pedido("GET", "/api/muestras", null), respuesta, null)).isFalse();
        assertThat(respuesta.getStatus()).isEqualTo(401);
        assertThat(respuesta.getContentAsString()).startsWith("Inicia sesión");
    }

    @Test
    void unaCabeceraQueNoEsBearerOVaciaCuentaComoSinToken() throws Exception {
        assertThat(interceptor.preHandle(pedido("GET", "/api/muestras", "Basic abc"), respuesta, null)).isFalse();
        assertThat(interceptor.preHandle(pedido("GET", "/api/muestras", "Bearer   "), new MockHttpServletResponse(), null)).isFalse();
        assertThat(respuesta.getStatus()).isEqualTo(401);
    }

    @Test
    void unTokenVencidoResponde401() throws Exception {
        when(autenticacion.usuarioDeToken("viejo")).thenReturn(Optional.empty());

        assertThat(interceptor.preHandle(pedido("GET", "/api/muestras", "Bearer viejo"), respuesta, null)).isFalse();
        assertThat(respuesta.getStatus()).isEqualTo(401);
        assertThat(respuesta.getContentAsString()).contains("expirada");
    }

    @Test
    void unRolSinPermisoResponde403() throws Exception {
        when(autenticacion.usuarioDeToken("t")).thenReturn(Optional.of(usuario(Rol.ANALISTA)));

        assertThat(interceptor.preHandle(pedido("DELETE", "/api/muestras/3", "Bearer t"), respuesta, null)).isFalse();
        assertThat(respuesta.getStatus()).isEqualTo(403);
        assertThat(respuesta.getContentAsString()).isEqualTo("Tu rol (ANALISTA) no permite esta acción");
    }

    @Test
    void conPermisoDejaPasarYGuardaAlUsuario() throws Exception {
        Usuario operador = usuario(Rol.OPERADOR);
        when(autenticacion.usuarioDeToken("t")).thenReturn(Optional.of(operador));
        MockHttpServletRequest pedido = pedido("POST", "/api/muestras", "Bearer t");

        assertThat(interceptor.preHandle(pedido, respuesta, null)).isTrue();
        assertThat(pedido.getAttribute(AutorizacionInterceptor.ATRIBUTO_USUARIO)).isEqualTo(operador);
    }

    @Test
    void lasPeticionesOptionsPasanSinToken() throws Exception {
        assertThat(interceptor.preHandle(pedido("OPTIONS", "/api/muestras", null), respuesta, null)).isTrue();
    }
}
