package org.example.ecommercebackend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "direccion")
public class Direccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id")
    private Long usuarioId;

    private String alias;
    private String direccion;
    private String distrito;
    private String provincia;
    private String departamento;

    @Column(name = "codigo_postal")
    private String codigoPostal;

    private String referencia;
    private boolean principal;

    public Direccion() {
        // Constructor vacío requerido por JPA.
    }

    public Long getId()                        { return id; }
    public Long getUsuarioId()                 { return usuarioId; }
    public void setUsuarioId(Long usuarioId)   { this.usuarioId = usuarioId; }
    public String getAlias()                   { return alias; }
    public void setAlias(String alias)         { this.alias = alias; }
    public String getDireccion()               { return direccion; }
    public void setDireccion(String d)         { this.direccion = d; }
    public String getDistrito()                { return distrito; }
    public void setDistrito(String d)          { this.distrito = d; }
    public String getProvincia()               { return provincia; }
    public void setProvincia(String p)         { this.provincia = p; }
    public String getDepartamento()            { return departamento; }
    public void setDepartamento(String d)      { this.departamento = d; }
    public String getCodigoPostal()            { return codigoPostal; }
    public void setCodigoPostal(String c)      { this.codigoPostal = c; }
    public String getReferencia()              { return referencia; }
    public void setReferencia(String r)        { this.referencia = r; }
    public boolean isPrincipal()               { return principal; }
    public void setPrincipal(boolean p)        { this.principal = p; }
}