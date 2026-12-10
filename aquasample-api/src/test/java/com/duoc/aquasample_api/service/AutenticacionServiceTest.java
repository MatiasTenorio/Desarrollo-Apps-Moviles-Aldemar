package com.duoc.aquasample_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.duoc.aquasample_api.config.InsforgeLogin;
import com.duoc.aquasample_api.dto.UsuarioResponse;
import com.duoc.aquasample_api.model.Rol;
import com.duoc.aquasample_api.model.Sesion;
import com.duoc.aquasample_api.model.Usuario;
import com.duoc.aquasample_api.repository.SesionRepository;
import com.duoc.aquasample_api.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AutenticacionServiceTest {

    @Mock
    private InsforgeLogin insforge;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SesionRepository sesionRepository;

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-08T12:00:00Z"), ZoneId.of("America/Santiago"));
    private AutenticacionService servicio;

    private final Usuario ana = new Usuario(5L, "ana@test.cl", "Ana", Rol.OPERADOR, null, null);

    @BeforeEach
    void setUp() {
        servicio = new AutenticacionService(insforge, usuarioService, usuarioRepository, sesionRepository, 30, reloj);
    }

    @Test
    void conClaveCorrectaCreaUnaSesionDe30DiasYGuardaSoloElHash() {
        when(insforge.verificar("ana@test.cl", "clave123")).thenReturn(InsforgeLogin.Resultado.VALIDO);
        when(usuarioService.registrarAcceso("ana@test.cl"))
                .thenReturn(new UsuarioResponse(5L, "ana@test.cl", "Ana", Rol.OPERADOR, null));
        when(usuarioRepository.findByCorreo("ana@test.cl")).thenReturn(Optional.of(ana));

        AutenticacionService.Resultado resultado = servicio.iniciarSesion(" Ana@Test.cl ", "clave123");

        assertThat(resultado.estado()).isEqualTo(AutenticacionService.Estado.OK);
        assertThat(resultado.sesion().getRol()).isEqualTo(Rol.OPERADOR);
        assertThat(resultado.sesion().getNombre()).isEqualTo("Ana");
        String token = resultado.sesion().getToken();
        assertThat(token).hasSizeGreaterThan(30);

        ArgumentCaptor<Sesion> guardada = ArgumentCaptor.forClass(Sesion.class);
        verify(sesionRepository).save(guardada.capture());
        assertThat(guardada.getValue().getTokenHash()).isEqualTo(AutenticacionService.hash(token)).isNotEqualTo(token);
        assertThat(guardada.getValue().getUsuario()).isEqualTo(ana);
        assertThat(guardada.getValue().getExpiraEn()).isEqualTo(LocalDateTime.now(reloj).plusDays(30));
    }

    @Test
    void siInsforgeRechazaNoSeCreaSesion() {
        when(insforge.verificar(anyString(), anyString())).thenReturn(InsforgeLogin.Resultado.CREDENCIALES_INVALIDAS);
        assertThat(servicio.iniciarSesion("a@test.cl", "x").estado()).isEqualTo(AutenticacionService.Estado.CREDENCIALES_INVALIDAS);

        when(insforge.verificar(anyString(), anyString())).thenReturn(InsforgeLogin.Resultado.CORREO_SIN_VERIFICAR);
        assertThat(servicio.iniciarSesion("a@test.cl", "x").estado()).isEqualTo(AutenticacionService.Estado.CORREO_SIN_VERIFICAR);

        when(insforge.verificar(anyString(), anyString())).thenReturn(InsforgeLogin.Resultado.NO_DISPONIBLE);
        AutenticacionService.Resultado caido = servicio.iniciarSesion("a@test.cl", "x");
        assertThat(caido.estado()).isEqualTo(AutenticacionService.Estado.INSFORGE_NO_DISPONIBLE);
        assertThat(caido.sesion()).isNull();

        verifyNoInteractions(usuarioService);
        verify(sesionRepository, never()).save(any());
    }

    @Test
    void unTokenVigenteDevuelveSuUsuarioYUnoVencidoNo() {
        when(sesionRepository.findById(AutenticacionService.hash("vigente")))
                .thenReturn(Optional.of(new Sesion("h", ana, null, LocalDateTime.now(reloj).plusDays(1))));
        when(sesionRepository.findById(AutenticacionService.hash("vencido")))
                .thenReturn(Optional.of(new Sesion("h", ana, null, LocalDateTime.now(reloj).minusMinutes(1))));
        when(sesionRepository.findById(AutenticacionService.hash("falso"))).thenReturn(Optional.empty());

        assertThat(servicio.usuarioDeToken("vigente")).contains(ana);
        assertThat(servicio.usuarioDeToken("vencido")).isEmpty();
        assertThat(servicio.usuarioDeToken("falso")).isEmpty();
        assertThat(servicio.usuarioDeToken(null)).isEmpty();
        assertThat(servicio.usuarioDeToken(" ")).isEmpty();
    }

    @Test
    void cerrarSesionBorraElTokenYSinTokenNoHaceNada() {
        servicio.cerrarSesion("t");
        verify(sesionRepository).deleteById(AutenticacionService.hash("t"));

        servicio.cerrarSesion(null);
        servicio.cerrarSesion("");
        verify(sesionRepository).deleteById(anyString());
    }

    @Test
    void elHashEsSha256EnHexadecimal() {
        assertThat(AutenticacionService.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
