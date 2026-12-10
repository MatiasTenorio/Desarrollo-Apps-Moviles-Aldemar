package com.duoc.aquasample_api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.duoc.aquasample_api.config.InsforgeCuentas.Registro;
import com.duoc.aquasample_api.config.InsforgeCuentas.Restablecer;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class InsforgeCuentasTest {

    private static final String URL = "https://demo.insforge.app";
    private static final String USERS = URL + "/api/auth/users";
    private static final String CANJE = URL + "/api/auth/email/exchange-reset-password-token";
    private static final String RESET = URL + "/api/auth/email/reset-password";

    private MockRestServiceServer servidor;

    private InsforgeCuentas crear() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        return new InsforgeCuentas(builder, URL, "anon");
    }

    @Test
    void sinUrlNoHayServicio() {
        InsforgeCuentas cuentas = new InsforgeCuentas(RestClient.builder(), " ", null);

        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.NO_DISPONIBLE);
        assertThat(cuentas.enviarCodigoRecuperacion("a@test.cl")).isFalse();
        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.NO_DISPONIBLE);
    }

    @Test
    void registrarDistingueCadaRespuesta() {
        InsforgeCuentas cuentas = crear();
        servidor.expect(requestTo(USERS))
                .andExpect(content().json("{\"email\":\"a@test.cl\",\"password\":\"clave123\",\"name\":\"Ana\"}"))
                .andRespond(withSuccess("{\"requireEmailVerification\": false}", MediaType.APPLICATION_JSON));
        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.CREADA);

        servidor.reset();
        servidor.expect(requestTo(USERS))
                .andRespond(withSuccess("{\"requireEmailVerification\": true}", MediaType.APPLICATION_JSON));
        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.CREADA_VERIFICAR_CORREO);

        servidor.reset();
        servidor.expect(requestTo(USERS)).andRespond(withStatus(HttpStatus.CONFLICT));
        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.YA_EXISTE);

        servidor.reset();
        servidor.expect(requestTo(USERS)).andRespond(withStatus(HttpStatus.BAD_REQUEST));
        assertThat(cuentas.registrar("a@test.cl", "corta", "Ana")).isEqualTo(Registro.RECHAZADA);

        servidor.reset();
        servidor.expect(requestTo(USERS)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.NO_DISPONIBLE);

        servidor.reset();
        servidor.expect(requestTo(USERS)).andRespond(pedido -> {
            throw new IOException("sin red");
        });
        assertThat(cuentas.registrar("a@test.cl", "clave123", "Ana")).isEqualTo(Registro.NO_DISPONIBLE);
    }

    @Test
    void enviarCodigo() {
        InsforgeCuentas cuentas = crear();
        servidor.expect(requestTo(URL + "/api/auth/email/send-reset-password"))
                .andExpect(content().json("{\"email\":\"a@test.cl\"}"))
                .andRespond(withSuccess());
        assertThat(cuentas.enviarCodigoRecuperacion("a@test.cl")).isTrue();

        servidor.reset();
        servidor.expect(requestTo(URL + "/api/auth/email/send-reset-password"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThat(cuentas.enviarCodigoRecuperacion("a@test.cl")).isFalse();

        servidor.reset();
        servidor.expect(requestTo(URL + "/api/auth/email/send-reset-password")).andRespond(pedido -> {
            throw new IOException("sin red");
        });
        assertThat(cuentas.enviarCodigoRecuperacion("a@test.cl")).isFalse();
    }

    @Test
    void restablecerCanjeaElCodigoYCambiaLaContrasena() {
        InsforgeCuentas cuentas = crear();
        servidor.expect(requestTo(CANJE))
                .andExpect(content().json("{\"email\":\"a@test.cl\",\"code\":\"123456\"}"))
                .andRespond(withSuccess("{\"token\":\"otp-1\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(RESET))
                .andExpect(content().json("{\"newPassword\":\"nueva123\",\"otp\":\"otp-1\"}"))
                .andRespond(withSuccess());

        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.CAMBIADA);
        servidor.verify();
    }

    @Test
    void restablecerConErrores() {
        InsforgeCuentas cuentas = crear();
        servidor.expect(requestTo(CANJE)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThat(cuentas.restablecer("a@test.cl", "000000", "nueva123")).isEqualTo(Restablecer.CODIGO_INVALIDO);

        servidor.reset();
        servidor.expect(requestTo(CANJE)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.CODIGO_INVALIDO);

        servidor.reset();
        servidor.expect(requestTo(CANJE)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.NO_DISPONIBLE);

        servidor.reset();
        servidor.expect(requestTo(CANJE)).andRespond(withSuccess("{\"token\":\"t\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(RESET)).andRespond(withStatus(HttpStatus.BAD_REQUEST));
        assertThat(cuentas.restablecer("a@test.cl", "123456", "corta")).isEqualTo(Restablecer.RECHAZADA);

        servidor.reset();
        servidor.expect(requestTo(CANJE)).andRespond(withSuccess("{\"token\":\"t\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(RESET)).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.NO_DISPONIBLE);

        servidor.reset();
        servidor.expect(requestTo(CANJE)).andRespond(pedido -> {
            throw new IOException("sin red");
        });
        assertThat(cuentas.restablecer("a@test.cl", "123456", "nueva123")).isEqualTo(Restablecer.NO_DISPONIBLE);
    }
}
