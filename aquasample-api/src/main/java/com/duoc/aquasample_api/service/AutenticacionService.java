package com.duoc.aquasample_api.service;

import com.duoc.aquasample_api.config.InsforgeLogin;
import com.duoc.aquasample_api.dto.LoginResponse;
import com.duoc.aquasample_api.dto.UsuarioResponse;
import com.duoc.aquasample_api.model.Sesion;
import com.duoc.aquasample_api.model.Usuario;
import com.duoc.aquasample_api.repository.SesionRepository;
import com.duoc.aquasample_api.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login de la API: Insforge confirma la contraseña y el backend entrega un
 * token propio, válido por varios días. Así el operador no pierde la sesión
 * en terreno y cada petición se valida sin consultar a Insforge.
 */
@Service
public class AutenticacionService {

    public enum Estado {
        OK,
        CREDENCIALES_INVALIDAS,
        CORREO_SIN_VERIFICAR,
        INSFORGE_NO_DISPONIBLE
    }

    public record Resultado(Estado estado, LoginResponse sesion) {
    }

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final InsforgeLogin insforge;
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final long diasDeSesion;
    private final Clock reloj;

    @Autowired
    public AutenticacionService(InsforgeLogin insforge, UsuarioService usuarioService,
                                UsuarioRepository usuarioRepository, SesionRepository sesionRepository,
                                @Value("${aquasample.sesion.dias:30}") long diasDeSesion) {
        this(insforge, usuarioService, usuarioRepository, sesionRepository, diasDeSesion, Clock.systemDefaultZone());
    }

    AutenticacionService(InsforgeLogin insforge, UsuarioService usuarioService, UsuarioRepository usuarioRepository,
                         SesionRepository sesionRepository, long diasDeSesion, Clock reloj) {
        this.insforge = insforge;
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.diasDeSesion = diasDeSesion;
        this.reloj = reloj;
    }

    @Transactional
    public Resultado iniciarSesion(String correo, String contrasena) {
        String limpio = correo.trim().toLowerCase();
        Estado estado = switch (insforge.verificar(limpio, contrasena)) {
            case VALIDO -> Estado.OK;
            case CREDENCIALES_INVALIDAS -> Estado.CREDENCIALES_INVALIDAS;
            case CORREO_SIN_VERIFICAR -> Estado.CORREO_SIN_VERIFICAR;
            case NO_DISPONIBLE -> Estado.INSFORGE_NO_DISPONIBLE;
        };
        if (estado != Estado.OK) {
            return new Resultado(estado, null);
        }
        UsuarioResponse datos = usuarioService.registrarAcceso(limpio);
        Usuario usuario = usuarioRepository.findByCorreo(limpio).orElseThrow();
        String token = nuevoToken();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        sesionRepository.save(new Sesion(hash(token), usuario, ahora, ahora.plusDays(diasDeSesion)));
        return new Resultado(Estado.OK, new LoginResponse(token, datos.getCorreo(), datos.getNombre(), datos.getRol()));
    }

    /** El usuario dueño de un token vigente; vacío si no existe o expiró. */
    @Transactional(readOnly = true)
    public Optional<Usuario> usuarioDeToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return sesionRepository.findById(hash(token))
                .filter(sesion -> sesion.getExpiraEn().isAfter(LocalDateTime.now(reloj)))
                .map(Sesion::getUsuario);
    }

    @Transactional
    public void cerrarSesion(String token) {
        if (token != null && !token.isBlank()) {
            sesionRepository.deleteById(hash(token));
        }
    }

    private static String nuevoToken() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
