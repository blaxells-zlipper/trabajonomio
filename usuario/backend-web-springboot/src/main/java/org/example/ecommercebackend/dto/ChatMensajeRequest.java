package org.example.ecommercebackend.dto;

import java.util.List;

public class ChatMensajeRequest {

    private String mensaje;
    private List<MensajeHistorial> historial;

    public ChatMensajeRequest() {
        // Constructor vacío requerido por JPA.
    }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public List<MensajeHistorial> getHistorial() { return historial; }
    public void setHistorial(List<MensajeHistorial> historial) { this.historial = historial; }

    public static class MensajeHistorial {
        private String rol;    // "user" | "assistant"
        private String texto;

        public MensajeHistorial() {
            // Constructor vacío requerido para deserialización JSON.
        }
        public MensajeHistorial(String rol, String texto) {
            this.rol = rol;
            this.texto = texto;
        }

        public String getRol() { return rol; }
        public void setRol(String rol) { this.rol = rol; }

        public String getTexto() { return texto; }
        public void setTexto(String texto) { this.texto = texto; }
    }
}