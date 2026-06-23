package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.dto.ChatMensajeRequest;
import org.example.ecommercebackend.dto.ChatRespuesta;
import org.example.ecommercebackend.service.ChatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {

    @Mock
    private ChatService chatService;

    @InjectMocks
    private ChatController chatController;

    @Test
    void chat_cuandoServicioResponde_debeRetornarRespuestaOk() {
        ChatMensajeRequest request = new ChatMensajeRequest();
        request.setMensaje("Recomiéndame una laptop para estudiar");

        List<ChatMensajeRequest.MensajeHistorial> historial = List.of(
                new ChatMensajeRequest.MensajeHistorial("user", "Hola"),
                new ChatMensajeRequest.MensajeHistorial("assistant", "Hola, ¿en qué puedo ayudarte?")
        );
        request.setHistorial(historial);

        when(chatService.responder(request.getMensaje(), request.getHistorial()))
                .thenReturn("Te recomiendo una laptop con 16GB de RAM y SSD.");

        ResponseEntity<ChatRespuesta> response = chatController.chat(request);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(
                "Te recomiendo una laptop con 16GB de RAM y SSD.",
                response.getBody().getRespuesta()
        );

        verify(chatService).responder(request.getMensaje(), request.getHistorial());
    }

    @Test
    void chat_cuandoServicioFalla_debeRetornarErrorInterno() {
        ChatMensajeRequest request = new ChatMensajeRequest();
        request.setMensaje("Quiero una PC gamer");
        request.setHistorial(List.of());

        when(chatService.responder(request.getMensaje(), request.getHistorial()))
                .thenThrow(new RuntimeException("Error de API"));

        ResponseEntity<ChatRespuesta> response = chatController.chat(request);

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(
                "Lo siento, ocurrió un error al procesar tu consulta. Por favor intenta nuevamente.",
                response.getBody().getRespuesta()
        );

        verify(chatService).responder(request.getMensaje(), request.getHistorial());
    }
}