package com.duoc.aquasample_api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.aquasample_api.config.InsforgeCuentas.Restablecer;
import com.duoc.aquasample_api.service.CuentaService;
import com.duoc.aquasample_api.service.CuentaService.Estado;
import com.duoc.aquasample_api.service.CuentaService.ResultadoRegistro;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestPropertySource(properties = "aquasample.auth.habilitada=false")
@WebMvcTest(CuentaController.class)
class CuentaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CuentaService cuentas;

    private static final String REGISTRO =
            "{ \"nombre\": \"Ana\", \"correo\": \"ana@test.cl\", \"contrasena\": \"clave123\" }";
    private static final String RESTABLECER =
            "{ \"correo\": \"ana@test.cl\", \"codigo\": \"123456\", \"contrasenaNueva\": \"nueva123\" }";

    private ResultActions enviar(String ruta, String cuerpo) throws Exception {
        return mockMvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private void registro(Estado estado, String detalle) {
        when(cuentas.registrar("Ana", "ana@test.cl", "clave123")).thenReturn(new ResultadoRegistro(estado, detalle));
    }

    @Test
    void registroCreado() throws Exception {
        registro(Estado.CREADA, null);
        enviar("/api/auth/registro", REGISTRO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificarCorreo").value(false));

        registro(Estado.VERIFICAR_CORREO, null);
        enviar("/api/auth/registro", REGISTRO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificarCorreo").value(true));
    }

    @Test
    void registroConErrores() throws Exception {
        registro(Estado.YA_EXISTE, null);
        enviar("/api/auth/registro", REGISTRO).andExpect(status().isConflict());

        registro(Estado.CORREO_INVALIDO, "El dominio test.cl no existe.");
        enviar("/api/auth/registro", REGISTRO)
                .andExpect(status().isBadRequest())
                .andExpect(content().string("El dominio test.cl no existe."));

        registro(Estado.RECHAZADA, null);
        enviar("/api/auth/registro", REGISTRO).andExpect(status().isBadRequest());

        registro(Estado.NO_DISPONIBLE, null);
        enviar("/api/auth/registro", REGISTRO).andExpect(status().isServiceUnavailable());
    }

    @Test
    void registroConContrasenaCortaNoLlegaAlServicio() throws Exception {
        enviar("/api/auth/registro", "{ \"nombre\": \"Ana\", \"correo\": \"ana@test.cl\", \"contrasena\": \"corta\" }")
                .andExpect(status().isBadRequest());
    }

    @Test
    void recuperar() throws Exception {
        when(cuentas.enviarCodigo("ana@test.cl")).thenReturn(true);
        enviar("/api/auth/recuperar", "{ \"correo\": \"ana@test.cl\" }").andExpect(status().isAccepted());

        when(cuentas.enviarCodigo("ana@test.cl")).thenReturn(false);
        enviar("/api/auth/recuperar", "{ \"correo\": \"ana@test.cl\" }").andExpect(status().isServiceUnavailable());
    }

    @Test
    void restablecerSegunElResultado() throws Exception {
        when(cuentas.restablecer("ana@test.cl", "123456", "nueva123")).thenReturn(Restablecer.CAMBIADA);
        enviar("/api/auth/restablecer", RESTABLECER).andExpect(status().isOk());

        when(cuentas.restablecer("ana@test.cl", "123456", "nueva123")).thenReturn(Restablecer.CODIGO_INVALIDO);
        enviar("/api/auth/restablecer", RESTABLECER)
                .andExpect(status().isBadRequest())
                .andExpect(content().string("El código no es válido o ya venció"));

        when(cuentas.restablecer("ana@test.cl", "123456", "nueva123")).thenReturn(Restablecer.RECHAZADA);
        enviar("/api/auth/restablecer", RESTABLECER).andExpect(status().isBadRequest());

        when(cuentas.restablecer("ana@test.cl", "123456", "nueva123")).thenReturn(Restablecer.NO_DISPONIBLE);
        enviar("/api/auth/restablecer", RESTABLECER).andExpect(status().isServiceUnavailable());
    }

    @Test
    void unCodigoQueNoSonSeisDigitosSeRechaza() throws Exception {
        enviar("/api/auth/restablecer", "{ \"correo\": \"ana@test.cl\", \"codigo\": \"12a\", \"contrasenaNueva\": \"nueva123\" }")
                .andExpect(status().isBadRequest());
    }
}
