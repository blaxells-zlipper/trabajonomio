package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.PasswordResetToken;
import org.example.ecommercebackend.model.Usuario;
import org.example.ecommercebackend.repository.DireccionRepository;
import org.example.ecommercebackend.repository.PasswordResetTokenRepository;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.example.ecommercebackend.security.JwtUtil;
import org.example.ecommercebackend.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private DireccionRepository direccionRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private UsuarioController usuarioController;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);

        usuario.setNombre("Steven");
        usuario.setApellidos("Saldaña");
        usuario.setCorreo("steven@test.com");
        usuario.setPassword("Password123");
        usuario.setRol("CLIENTE");
        usuario.setActivo(true);
        usuario.setFotoPerfil("");
    }

    @Test
    void registrar_cuandoCorreoNoExiste_debeCrearUsuario() {
        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(null);

        when(repository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> response = usuarioController.registrar(usuario);

        assertEquals(201, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Usuario registrado correctamente"));
        assertEquals("CLIENTE", usuario.getRol());
        assertTrue(usuario.getActivo());

        verify(repository).findByCorreo("steven@test.com");
        verify(repository).save(usuario);
    }

    @Test
    void registrar_cuandoCorreoYaExiste_debeRetornarConflict() {
        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        ResponseEntity<?> response = usuarioController.registrar(usuario);

        assertEquals(409, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("El correo ya está registrado"));

        verify(repository).findByCorreo("steven@test.com");
        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void login_cuandoCredencialesSonCorrectas_debeRetornarToken() {
        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        when(jwtUtil.generarToken("steven@test.com"))
                .thenReturn("token-falso");

        ResponseEntity<?> response = usuarioController.login(
                Map.of(
                        "correo", "steven@test.com",
                        "password", "Password123"
                )
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("token-falso"));
        assertTrue(response.getBody().toString().contains("Steven"));

        verify(repository).findByCorreo("steven@test.com");
        verify(jwtUtil).generarToken("steven@test.com");
    }

    @Test
    void login_cuandoPasswordEsIncorrecta_debeRetornarUnauthorized() {
        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        ResponseEntity<?> response = usuarioController.login(
                Map.of(
                        "correo", "steven@test.com",
                        "password", "incorrecta"
                )
        );

        assertEquals(401, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Credenciales incorrectas"));

        verify(jwtUtil, never()).generarToken(anyString());
    }

    @Test
    void login_cuandoUsuarioEstaDesactivado_debeRetornarForbidden() {
        usuario.setActivo(false);

        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        ResponseEntity<?> response = usuarioController.login(
                Map.of(
                        "correo", "steven@test.com",
                        "password", "Password123"
                )
        );

        assertEquals(403, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Tu cuenta ha sido desactivada"));

        verify(jwtUtil, never()).generarToken(anyString());
    }

    @Test
    void getPerfil_cuandoUsuarioExiste_debeRetornarPerfil() {
        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = usuarioController.getPerfil(1L);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Steven"));
        assertTrue(response.getBody().toString().contains("steven@test.com"));

        verify(repository).findById(1L);
    }

    @Test
    void getPerfil_cuandoUsuarioNoExiste_debeRetornarNotFound() {
        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = usuarioController.getPerfil(99L);

        assertEquals(404, response.getStatusCode().value());

        verify(repository).findById(99L);
    }

    @Test
    void cambiarPassword_cuandoPasswordActualEsCorrecta_debeActualizarPassword() {
        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = usuarioController.cambiarPassword(
                1L,
                Map.of(
                        "passwordActual", "Password123",
                        "passwordNueva", "NuevaPassword123"
                )
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals("NuevaPassword123", usuario.getPassword());
        assertTrue(response.getBody().toString().contains("Contraseña actualizada correctamente"));

        verify(repository).save(usuario);
    }

    @Test
    void cambiarPassword_cuandoPasswordActualEsIncorrecta_debeRetornarBadRequest() {
        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = usuarioController.cambiarPassword(
                1L,
                Map.of(
                        "passwordActual", "incorrecta",
                        "passwordNueva", "NuevaPassword123"
                )
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("La contraseña actual es incorrecta"));

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void solicitarRecuperacion_cuandoCorreoExiste_debeCrearTokenYEnviarCorreo() {
        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        ResponseEntity<?> response = usuarioController.solicitarRecuperacion(
                Map.of("correo", "steven@test.com")
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Si el correo está registrado"));

        verify(tokenRepository).deleteByCorreo("steven@test.com");
        verify(tokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).enviarEnlaceRecuperacion(eq("steven@test.com"), anyString());
    }

    @Test
    void resetPassword_cuandoTokenEsValido_debeActualizarPassword() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "token123",
                "steven@test.com",
                LocalDateTime.now().plusMinutes(10)
        );

        when(tokenRepository.findByToken("token123"))
                .thenReturn(Optional.of(resetToken));

        when(repository.findByCorreo("steven@test.com"))
                .thenReturn(usuario);

        ResponseEntity<?> response = usuarioController.resetPassword(
                Map.of(
                        "token", "token123",
                        "nuevaPassword", "NuevaPassword123"
                )
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals("NuevaPassword123", usuario.getPassword());
        assertTrue(resetToken.isUsado());
        assertTrue(response.getBody().toString().contains("Contraseña actualizada correctamente"));

        verify(repository).save(usuario);
        verify(tokenRepository).save(resetToken);
    }

    @Test
    void resetPassword_cuandoPasswordEsDebil_debeRetornarBadRequest() {
        ResponseEntity<?> response = usuarioController.resetPassword(
                Map.of(
                        "token", "token123",
                        "nuevaPassword", "abc"
                )
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("La contraseña debe tener al menos 8 caracteres"));

        verify(tokenRepository, never()).findByToken(anyString());
        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void toggleActivo_cuandoUsuarioClienteExiste_debeCambiarEstado() {
        usuario.setRol("CLIENTE");
        usuario.setActivo(true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = usuarioController.toggleActivo(1L);

        assertEquals(200, response.getStatusCode().value());
        assertFalse(usuario.getActivo());
        assertTrue(response.getBody().toString().contains("Cuenta desactivada correctamente"));

        verify(repository).save(usuario);
    }

    @Test
    void toggleActivo_cuandoUsuarioEsAdmin_debeRetornarForbidden() {
        usuario.setRol("ADMIN");

        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = usuarioController.toggleActivo(1L);

        assertEquals(403, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("No se puede desactivar una cuenta de administrador"));

        verify(repository, never()).save(any(Usuario.class));
    }
}