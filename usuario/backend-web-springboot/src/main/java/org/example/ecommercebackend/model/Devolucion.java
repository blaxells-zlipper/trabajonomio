package org.example.ecommercebackend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "devolucion")
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pedido_id", nullable = false)
    private Long pedidoId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "numero_orden", nullable = false)
    private String numeroOrden;

    @Column(nullable = false)
    private String motivo;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private String estado;

    @Column(name = "tipo_resolucion")
    private String tipoResolucion;

    @Column(name = "comentario_admin", length = 500)
    private String comentarioAdmin;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;


    @Column(name = "foto1", columnDefinition = "LONGTEXT")
    private String foto1;

    @Column(name = "foto2", columnDefinition = "LONGTEXT")
    private String foto2;

    @Column(name = "foto3", columnDefinition = "LONGTEXT")
    private String foto3;

    @Column(name = "banco")
    private String banco;

    @Column(name = "tipo_cuenta")
    private String tipoCuenta;

    @Column(name = "numero_cci", length = 20)
    private String numeroCci;

    @Column(name = "datos_bancarios_enviados")
    private Boolean datosBancariosEnviados = false;

    public Devolucion() {
        // Constructor vacío requerido por JPA.

    }


    public Long getId() { return id; }

    public Long getPedidoId() { return pedidoId; }
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public String getNumeroOrden() { return numeroOrden; }
    public void setNumeroOrden(String numeroOrden) { this.numeroOrden = numeroOrden; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getTipoResolucion() { return tipoResolucion; }
    public void setTipoResolucion(String tipoResolucion) { this.tipoResolucion = tipoResolucion; }

    public String getComentarioAdmin() { return comentarioAdmin; }
    public void setComentarioAdmin(String comentarioAdmin) { this.comentarioAdmin = comentarioAdmin; }

    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }

    public LocalDateTime getFechaResolucion() { return fechaResolucion; }
    public void setFechaResolucion(LocalDateTime fechaResolucion) { this.fechaResolucion = fechaResolucion; }

    public String getFoto1() { return foto1; }
    public void setFoto1(String foto1) { this.foto1 = foto1; }

    public String getFoto2() { return foto2; }
    public void setFoto2(String foto2) { this.foto2 = foto2; }

    public String getFoto3() { return foto3; }
    public void setFoto3(String foto3) { this.foto3 = foto3; }

    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }

    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }

    public String getNumeroCci() { return numeroCci; }
    public void setNumeroCci(String numeroCci) { this.numeroCci = numeroCci; }

    public Boolean getDatosBancariosEnviados() { return datosBancariosEnviados; }
    public void setDatosBancariosEnviados(Boolean datosBancariosEnviados) {
        this.datosBancariosEnviados = datosBancariosEnviados;
    }
}