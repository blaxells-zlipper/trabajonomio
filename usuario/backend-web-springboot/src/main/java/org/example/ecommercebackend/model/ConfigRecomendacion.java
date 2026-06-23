package org.example.ecommercebackend.model;

import jakarta.persistence.*;

/**
 * HU-19: Configuración del motor de recomendaciones.
 * El administrador puede ajustar pesos y forzar destacados/promociones.
 * Solo existe UN registro (id=1). Se actualiza en caliente sin reiniciar.
 */
@Entity
@Table(name = "config_recomendacion")
public class ConfigRecomendacion {

    @Id
    private Long id = 1L; // Singleton — siempre id=1

    /**
     * Pesos que determinan cuánto influye cada señal en el score final.
     * Todos son porcentajes enteros (0-100). El sistema los normaliza internamente.
     */
    @Column(name = "peso_pedidos", nullable = false)
    private Integer pesoPedidos = 40;       // historial de compras

    @Column(name = "peso_favoritos", nullable = false)
    private Integer pesoFavoritos = 30;     // productos marcados como favorito

    @Column(name = "peso_visitas", nullable = false)
    private Integer pesoVisitas = 20;       // visitas al detalle del producto

    @Column(name = "peso_resenas", nullable = false)
    private Integer pesoResenas = 10;       // calificaciones ≥ 4 estrellas

    /**
     * HU-19: Forzar aparición de productos destacados y/o en promoción.
     * Si true, esos productos tienen prioridad en el top de resultados.
     */
    @Column(name = "forzar_destacados", nullable = false)
    private Boolean forzarDestacados = false;

    @Column(name = "forzar_promociones", nullable = false)
    private Boolean forzarPromociones = false;

    /**
     * Cuántos productos mostrar en la sección de recomendaciones (mín 5).
     */
    @Column(name = "cantidad_resultados", nullable = false)
    private Integer cantidadResultados = 8;

    public ConfigRecomendacion() {
        // Constructor vacío requerido por JPA.
    }

    public Long getId()                              { return id; }
    public void setId(Long id)                       { this.id = id; }

    public Integer getPesoPedidos()                  { return pesoPedidos; }
    public void setPesoPedidos(Integer v)            { this.pesoPedidos = v; }

    public Integer getPesoFavoritos()                { return pesoFavoritos; }
    public void setPesoFavoritos(Integer v)          { this.pesoFavoritos = v; }

    public Integer getPesoVisitas()                  { return pesoVisitas; }
    public void setPesoVisitas(Integer v)            { this.pesoVisitas = v; }

    public Integer getPesoResenas()                  { return pesoResenas; }
    public void setPesoResenas(Integer v)            { this.pesoResenas = v; }

    public Boolean getForzarDestacados()             { return forzarDestacados; }
    public void setForzarDestacados(Boolean v)       { this.forzarDestacados = v; }

    public Boolean getForzarPromociones()            { return forzarPromociones; }
    public void setForzarPromociones(Boolean v)      { this.forzarPromociones = v; }

    public Integer getCantidadResultados()           { return cantidadResultados; }
    public void setCantidadResultados(Integer v)     { this.cantidadResultados = v; }
}