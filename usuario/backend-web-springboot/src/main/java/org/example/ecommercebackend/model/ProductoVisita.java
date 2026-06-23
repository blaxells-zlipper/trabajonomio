package org.example.ecommercebackend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * HU-04: Registra cada vez que un usuario visita el detalle de un producto.
 * Esta tabla alimenta el motor de recomendaciones junto con favoritos y pedidos.
 */
@Entity
@Table(name = "producto_visita")
public class ProductoVisita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(name = "fecha_visita", nullable = false)
    private LocalDateTime fechaVisita;

    public ProductoVisita() {}

    public ProductoVisita(Long usuarioId, Producto producto) {
        this.usuarioId   = usuarioId;
        this.producto    = producto;
        this.fechaVisita = LocalDateTime.now();
    }

    public Long getId()                        { return id; }
    public Long getUsuarioId()                 { return usuarioId; }
    public void setUsuarioId(Long usuarioId)   { this.usuarioId = usuarioId; }
    public Producto getProducto()              { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public LocalDateTime getFechaVisita()      { return fechaVisita; }
    public void setFechaVisita(LocalDateTime f){ this.fechaVisita = f; }
}