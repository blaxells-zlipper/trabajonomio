package org.example.ecommercebackend.dto;

public class ChatRespuesta {

    private String respuesta;

    public ChatRespuesta() {}
    public ChatRespuesta(String respuesta) { this.respuesta = respuesta; }

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
}