package com.lmoving.intranet.cic;

import java.time.LocalDateTime;

import com.lmoving.intranet.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "cic_induccion_registro",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_cic_induccion_usuario",
        columnNames = {"induccion_id", "username"}
    )
)
public class CicInduccionRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "induccion_id", nullable = false)
    private CicInduccion induccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "username", referencedColumnName = "username", nullable = false)
    private User usuario;

    @Column(name = "revisada_en")
    private LocalDateTime revisadaEn;

    @Column(name = "vista_en")
    private LocalDateTime vistaEn;

    @Column(name = "segundos_visualizados", nullable = false)
    private Integer segundosVisualizados = 0;

    @Column(name = "duracion_segundos")
    private Integer duracionSegundos;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @PrePersist
    protected void onCreate() {
        LocalDateTime ahora = LocalDateTime.now();
        if (creadoEn == null) creadoEn = ahora;
        actualizadoEn = ahora;
    }

    @PreUpdate
    protected void onUpdate() {
        actualizadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public CicInduccion getInduccion() { return induccion; }
    public void setInduccion(CicInduccion induccion) { this.induccion = induccion; }
    public User getUsuario() { return usuario; }
    public void setUsuario(User usuario) { this.usuario = usuario; }
    public LocalDateTime getRevisadaEn() { return revisadaEn; }
    public void setRevisadaEn(LocalDateTime revisadaEn) { this.revisadaEn = revisadaEn; }
    public LocalDateTime getVistaEn() { return vistaEn; }
    public void setVistaEn(LocalDateTime vistaEn) { this.vistaEn = vistaEn; }
    public Integer getSegundosVisualizados() { return segundosVisualizados; }
    public void setSegundosVisualizados(Integer segundosVisualizados) { this.segundosVisualizados = segundosVisualizados; }
    public Integer getDuracionSegundos() { return duracionSegundos; }
    public void setDuracionSegundos(Integer duracionSegundos) { this.duracionSegundos = duracionSegundos; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
}
