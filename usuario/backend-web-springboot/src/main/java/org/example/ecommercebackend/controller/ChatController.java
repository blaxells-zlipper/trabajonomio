package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.dto.ChatMensajeRequest;
import org.example.ecommercebackend.dto.ChatRespuesta;
import org.example.ecommercebackend.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * POST /chat/mensaje
     * Body: { "mensaje": "...", "historial": [ { "rol": "user"|"assistant", "texto": "..." } ] }
     * Response: { "respuesta": "..." }
     */
    @PostMapping("/mensaje")
    public ResponseEntity<ChatRespuesta> chat(@RequestBody ChatMensajeRequest request) {
        try {
            String respuesta = chatService.responder(
                    request.getMensaje(),
                    request.getHistorial()
            );
            return ResponseEntity.ok(new ChatRespuesta(respuesta));
        } catch (Exception e) {
            return ResponseEntity
                    .internalServerError()
                    .body(new ChatRespuesta("Lo siento, ocurrió un error al procesar tu consulta. Por favor intenta nuevamente."));
        }
    }
}