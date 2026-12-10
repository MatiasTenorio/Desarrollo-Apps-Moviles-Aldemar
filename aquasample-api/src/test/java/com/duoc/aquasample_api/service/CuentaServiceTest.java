package com.duoc.aquasample_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.aquasample_api.config.InsforgeCuentas;
import com.duoc.aquasample_api.config.InsforgeCuentas.Registro;
import com.duoc.aquasample_api.config.InsforgeCuentas.Restablecer;
import com.duoc.aquasample_api.service.CuentaService.Estado;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    private InsforgeCuentas insforge;

    @Mock
    private UsuarioService usuarioService;

    private CuentaService cuentas;

    @BeforeEach
    void setUp() {
        cuentas = new CuentaService(insforge, usuarioService);
    }

    private void registro(Registro resultado) {
        when(usuarioService.problemaConCorreo("ana@test.cl")).thenReturn(Optional.empty());
        when(insforge.registrar("ana@test.cl", "clave123", "Ana")).thenReturn(resultado);
    }

    @Test
    void cuentaCreadaQuedaComoOperador() {
        registro(Registro.CREADA);

        assertThat(cuentas.registrar(" Ana ", " Ana@Test.cl ", "clave123").estado()).isEqualTo(Estado.CREADA);
        verify(usuarioService).registrarNuevo("ana@test.cl", " Ana ");
    }

    @Test
    void cuentaQuePideVerificarCorreo() {
        registro(Registro.CREADA_VERIFICAR_CORREO);

        assertThat(cuentas.registrar("Ana", "ana@test.cl", "clave123").estado()).isEqualTo(Estado.VERIFICAR_CORREO);
        verify(usuarioService).registrarNuevo("ana@test.cl", "Ana");
    }

    @Test
    void erroresDeInsforgeNoCreanUsuario() {
        registro(Registro.YA_EXISTE);
        assertThat(cuentas.registrar("Ana", "ana@test.cl", "clave123").estado()).isEqualTo(Estado.YA_EXISTE);

        registro(Registro.RECHAZADA);
        assertThat(cuentas.registrar("Ana", "ana@test.cl", "clave123").estado()).isEqualTo(Estado.RECHAZADA);

        registro(Registro.NO_DISPONIBLE);
        assertThat(cuentas.registrar("Ana", "ana@test.cl", "clave123").estado()).isEqualTo(Estado.NO_DISPONIBLE);

        verify(usuarioService, never()).registrarNuevo(anyString(), anyString());
    }

    @Test
    void unDominioInexistenteNiSiquieraLlegaAInsforge() {
        when(usuarioService.problemaConCorreo("ana@noexiste.cl")).thenReturn(Optional.of("El dominio noexiste.cl no existe."));

        CuentaService.ResultadoRegistro resultado = cuentas.registrar("Ana", "ana@noexiste.cl", "clave123");

        assertThat(resultado.estado()).isEqualTo(Estado.CORREO_INVALIDO);
        assertThat(resultado.detalle()).contains("noexiste.cl");
        verify(insforge, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    void recuperarNormalizaElCorreo() {
        when(insforge.enviarCodigoRecuperacion("ana@test.cl")).thenReturn(true);
        when(insforge.restablecer("ana@test.cl", "123456", "nueva123")).thenReturn(Restablecer.CAMBIADA);

        assertThat(cuentas.enviarCodigo(" ANA@test.cl")).isTrue();
        assertThat(cuentas.restablecer("ana@test.cl ", " 123456 ", "nueva123")).isEqualTo(Restablecer.CAMBIADA);
    }
}
