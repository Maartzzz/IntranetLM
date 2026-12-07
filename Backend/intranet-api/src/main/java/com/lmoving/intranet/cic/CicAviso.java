package com.lmoving.intranet.cic;

import java.time.LocalDateTime;
import com.lmoving.intranet.user.User;
import jakarta.persistence.*;

@Entity
@Table(name = "cic_aviso")
public class CicAviso {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, length=200) private String titulo;
    @Column(length=500) private String resumen;
    @Column(nullable=false, columnDefinition="TEXT") private String contenido;
    @Column(nullable=false, length=15) private String prioridad="NORMAL";
    @Column(nullable=false, length=20) private String estado="BORRADOR";
    @Column(name="vigente_desde") private LocalDateTime vigenteDesde;
    @Column(name="vigente_hasta") private LocalDateTime vigenteHasta;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="creado_por", referencedColumnName="username", nullable=false)
    private User creadoPor;
    @Column(name="creado_en", nullable=false, updatable=false) private LocalDateTime creadoEn;
    @Column(name="actualizado_en", nullable=false) private LocalDateTime actualizadoEn;
    @Column(name="publicado_en") private LocalDateTime publicadoEn;
    @Column(name="imagen_archivo", length=255) private String imagenArchivo;
    @Column(name="imagen_mime", length=100) private String imagenMime;
    @Column(name="imagen_tamano_bytes") private Long imagenTamanoBytes;
    @PrePersist void onCreate(){ LocalDateTime now=LocalDateTime.now(); creadoEn=now; actualizadoEn=now; }
    @PreUpdate void onUpdate(){ actualizadoEn=LocalDateTime.now(); }
    public Long getId(){return id;} public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
    public String getResumen(){return resumen;} public void setResumen(String v){resumen=v;}
    public String getContenido(){return contenido;} public void setContenido(String v){contenido=v;}
    public String getPrioridad(){return prioridad;} public void setPrioridad(String v){prioridad=v;}
    public String getEstado(){return estado;} public void setEstado(String v){estado=v;}
    public LocalDateTime getVigenteDesde(){return vigenteDesde;} public void setVigenteDesde(LocalDateTime v){vigenteDesde=v;}
    public LocalDateTime getVigenteHasta(){return vigenteHasta;} public void setVigenteHasta(LocalDateTime v){vigenteHasta=v;}
    public User getCreadoPor(){return creadoPor;} public void setCreadoPor(User v){creadoPor=v;}
    public LocalDateTime getCreadoEn(){return creadoEn;} public LocalDateTime getActualizadoEn(){return actualizadoEn;}
    public LocalDateTime getPublicadoEn(){return publicadoEn;} public void setPublicadoEn(LocalDateTime v){publicadoEn=v;}
    public String getImagenArchivo(){return imagenArchivo;} public void setImagenArchivo(String v){imagenArchivo=v;}
    public String getImagenMime(){return imagenMime;} public void setImagenMime(String v){imagenMime=v;}
    public Long getImagenTamanoBytes(){return imagenTamanoBytes;} public void setImagenTamanoBytes(Long v){imagenTamanoBytes=v;}
}
