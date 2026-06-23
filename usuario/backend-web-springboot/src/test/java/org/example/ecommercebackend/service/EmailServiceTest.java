package org.example.ecommercebackend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:5173");
    }

    @Test
    void enviarEnlaceRecuperacion_debeEnviarCorreoConToken() {
        emailService.enviarEnlaceRecuperacion("cliente@test.com", "token123");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mensaje = captor.getValue();

        assertArrayEquals(new String[]{"cliente@test.com"}, mensaje.getTo());
        assertEquals("TechNova AI — Recuperación de contraseña", mensaje.getSubject());
        assertNotNull(mensaje.getText());
        assertTrue(mensaje.getText().contains("http://localhost:5173/reset-password/token123"));
    }

    @Test
    void enviarCambioEstadoPedido_debeEnviarCorreoConEstadoActualizado() {
        emailService.enviarCambioEstadoPedido("cliente@test.com", "TN-ABC123", "ENTREGADO");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mensaje = captor.getValue();

        assertArrayEquals(new String[]{"cliente@test.com"}, mensaje.getTo());
        assertTrue(mensaje.getSubject().contains("TN-ABC123"));
        assertNotNull(mensaje.getText());
        assertTrue(mensaje.getText().contains("ENTREGADO"));
    }

    @Test
    void enviarConfirmacionDevolucion_debeEnviarCorreoDeConfirmacion() {
        emailService.enviarConfirmacionDevolucion("cliente@test.com", "TN-DEV123");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mensaje = captor.getValue();

        assertArrayEquals(new String[]{"cliente@test.com"}, mensaje.getTo());
        assertEquals("TechNova AI – Solicitud de devolución recibida", mensaje.getSubject());
        assertNotNull(mensaje.getText());
        assertTrue(mensaje.getText().contains("TN-DEV123"));
    }

    @Test
    void enviarResolucionDevolucion_cuandoAprobada_debeEnviarCorreoAprobado() {
        emailService.enviarResolucionDevolucion(
                "cliente@test.com",
                "TN-DEV123",
                "APROBADA",
                "Tu devolución fue aprobada."
        );

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mensaje = captor.getValue();

        assertArrayEquals(new String[]{"cliente@test.com"}, mensaje.getTo());
        assertNotNull(mensaje.getSubject());
        assertTrue(mensaje.getSubject().contains("aprobada"));
        assertNotNull(mensaje.getText());
        assertTrue(mensaje.getText().contains("APROBADA"));
        assertTrue(mensaje.getText().contains("Tu devolución fue aprobada."));
    }

    @Test
    void enviarResolucionDevolucion_cuandoRechazada_debeEnviarCorreoRechazado() {
        emailService.enviarResolucionDevolucion(
                "cliente@test.com",
                "TN-DEV123",
                "RECHAZADA",
                "No cumple las condiciones."
        );

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mensaje = captor.getValue();

        assertArrayEquals(new String[]{"cliente@test.com"}, mensaje.getTo());
        assertNotNull(mensaje.getSubject());
        assertTrue(mensaje.getSubject().contains("rechazada"));
        assertNotNull(mensaje.getText());
        assertTrue(mensaje.getText().contains("RECHAZADA"));
        assertTrue(mensaje.getText().contains("No cumple las condiciones."));
    }
}