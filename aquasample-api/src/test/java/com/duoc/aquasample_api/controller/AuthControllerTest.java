package com.duoc.aquasample_api.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.aquasample_api.dto.LoginResponse;
import com.duoc.aquasample_api.model.Rol;
import com.duoc.aquasample_api.service.AutenticacionService;
import com.duoc.aquasample_api.service.AutenticacionService.Estado;
import com.duoc.aquasample_api.service.AutenticacionService.Resultado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@TestPropertySource(properties = "aquasample.auth.habilitada=false")
@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticacionService autenticacion;

    private static final String CUERPO = "{ \"correo\": \"ana@test.cl\", \"contrasena\": \"clave123\" }";

    private void login(Estado estado, LoginResponse sesion) {
        when(autenticacion.iniciarSesion("ana@test.cl", "clave123")).thenReturn(new Resultado(estado, sesion));
    }

    @Test
    void loginCorrectoDevuelveTokenYRol() throws Exception {
        login(Estado.OK, new LoginResponse("tok", "ana@test.cl", "Ana", Rol.ANALISTA));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.rol").value("ANALISTA"));
    }

    @Test
    void claveIncorrectaDevuelve401() throws Exception {
        login(Estado.CREDENCIALES_INVALIDAS, null);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Correo o contraseña incorrectos"));
    }

    @Test
    void correoSinVerificarDevuelve403YSinInsforge503() throws Exception {
        login(Estado.CORREO_SIN_VERIFICAR, null);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isForbidden());

        login(Estado.INSFORGE_NO_DISPONIBLE, null);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void loginSinContrasenaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"correo\": \"ana@test.cl\", \"contrasena\": \"\" }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logoutCierraLaSesionDelToken() throws Exception {
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer tok"))
                .andExpect(status().isNoContent());

        verify(autenticacion).cerrarSesion("tok");
    }
}
