package org.example.ecommercebackend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public void enviarEnlaceRecuperacion(String correoDestino, String token) {
        String enlace = frontendUrl + "/reset-password/" + token;

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(correoDestino);
        mensaje.setSubject("TechNova AI — Recuperación de contraseña");
        mensaje.setText(
                "Hola,\n\n" +
                        "Recibimos una solicitud para restablecer la contraseña de tu cuenta en TechNova AI.\n\n" +
                        "Haz clic en el siguiente enlace para crear una nueva contraseña:\n" +
                        enlace + "\n\n" +
                        "Este enlace expirará en 30 minutos.\n\n" +
                        "Si no solicitaste este cambio, puedes ignorar este correo.\n\n" +
                        "— El equipo de TechNova AI"
        );

        mailSender.send(mensaje);
    }

    public void enviarCambioEstadoPedido(String correo, String numeroOrden, String nuevoEstado) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(correo);
        mensaje.setSubject("TechNova AI — Tu pedido " + numeroOrden + " fue actualizado");
        mensaje.setText(
                "Hola,\n\n" +
                        "El estado de tu pedido " + numeroOrden +
                        " ha sido actualizado a: " + nuevoEstado + ".\n\n" +
                        "Puedes revisar el detalle en tu cuenta de TechNova AI.\n\n" +
                        "— El equipo de TechNova AI"
        );
        mailSender.send(mensaje);
    }

    public void enviarConfirmacionDevolucion(String correoDestino, String numeroOrden) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(correoDestino);
        mensaje.setSubject("TechNova AI – Solicitud de devolución recibida");
        mensaje.setText(
                "Hemos recibido tu solicitud de devolución para el pedido " + numeroOrden + ".\n\n" +
                        "Nuestro equipo revisará tu caso en los próximos días hábiles y te notificaremos " +
                        "con el resultado.\n\n" +
                        "Puedes hacer seguimiento desde la sección \"Mis Pedidos\" en TechNova AI.\n\n" +
                        "Gracias por tu confianza.\n— Equipo TechNova AI"
        );
        mailSender.send(mensaje);
    }

    public void enviarResolucionDevolucion(String correoDestino,
                                           String numeroOrden,
                                           String estado,
                                           String comentarioAdmin) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(correoDestino);

        boolean aprobada = "APROBADA".equalsIgnoreCase(estado);

        mensaje.setSubject("TechNova AI – Devolución " + (aprobada ? "aprobada" : "rechazada")
                + " – " + numeroOrden);

        String cuerpo = aprobada
                ? "¡Buenas noticias! Tu solicitud de devolución para el pedido " + numeroOrden +
                  " ha sido APROBADA.\n\n" +
                  "Recibirás instrucciones adicionales para el reembolso o cambio en breve."
                : "Tu solicitud de devolución para el pedido " + numeroOrden +
                  " ha sido RECHAZADA.";

        if (comentarioAdmin != null && !comentarioAdmin.isBlank()) {
            cuerpo += "\n\nComentario del equipo TechNova:\n" + comentarioAdmin;
        }

        cuerpo += "\n\nSi tienes dudas, contáctanos.\n— Equipo TechNova AI";

        mensaje.setText(cuerpo);
        mailSender.send(mensaje);
    }
}