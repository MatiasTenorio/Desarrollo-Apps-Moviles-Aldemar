package com.duoc.aquasample_api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class InsforgeLoginTest {

    private static final String URL = "https://demo.insforge.app";

    private MockRestServiceServer servidor;

    private InsforgeLogin crear(String anonKey) {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        return new InsforgeLogin(builder, URL + "/", anonKey);
    }

    @Test
    void credencialesCorrectasSonValidas() {
        InsforgeLogin login = crear("anon");
        servidor.expect(requestTo(URL + "/api/auth/sessions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer anon"))
                .andExpect(content().json("{\"email\": \"a@test.cl\", \"password\": \"clave\"}"))
                .andRespond(withSuccess());

        assertThat(login.verificar("a@test.cl", "clave")).isEqualTo(InsforgeLogin.Resultado.VALIDO);
        servidor.verify();
    }

    @Test
    void cadaCodigoDeErrorTieneSuResultado() {
        InsforgeLogin login = crear(null);
        servidor.expect(requestTo(URL + "/api/auth/sessions")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThat(login.verificar("a@test.cl", "x")).isEqualTo(InsforgeLogin.Resultado.CREDENCIALES_INVALIDAS);

        servidor.reset();
        servidor.expect(requestTo(URL + "/api/auth/sessions")).andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertThat(login.verificar("a@test.cl", "x")).isEqualTo(InsforgeLogin.Resultado.CORREO_SIN_VERIFICAR);

        servidor.reset();
        servidor.expect(requestTo(URL + "/api/auth/sessions")).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        assertThat(login.verificar("a@test.cl", "x")).isEqualTo(InsforgeLogin.Resultado.NO_DISPONIBLE);

        servidor.reset();
        servidor.expect(requestTo(URL + "/api/auth/sessions")).andRespond(pedido -> {
            throw new IOException("sin red");
        });
        assertThat(login.verificar("a@test.cl", "x")).isEqualTo(InsforgeLogin.Resultado.NO_DISPONIBLE);
    }

    @Test
    void sinUrlConfiguradaNoEstaDisponible() {
        assertThat(new InsforgeLogin(" ", "anon").verificar("a@test.cl", "x")).isEqualTo(InsforgeLogin.Resultado.NO_DISPONIBLE);
    }
}
