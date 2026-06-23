package org.example.ecommercebackend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(nullable = false)
    private String correo;

    @Column(nullable = false)
    private LocalDateTime expiracion;

    private boolean usado = false;

    public PasswordResetToken() {}

    public PasswordResetToken(String token, String correo, LocalDateTime expiracion) {
        this.token      = token;
        this.correo     = correo;
        this.expiracion = expiracion;
    }

    public Long getId()                      { return id; }
    public String getToken()                 { return token; }
    public String getCorreo()                { return correo; }
    public LocalDateTime getExpiracion()     { return expiracion; }
    public boolean isUsado()                 { return usado; }

    public void setUsado(boolean usado)      { this.usado = usado; }
}