package com.lmoving.intranet.cic.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lmoving.intranet.audit.AuditLogService;
import com.lmoving.intranet.cic.CicEvento;
import com.lmoving.intranet.cic.dto.CicEventoResponse;
import com.lmoving.intranet.cic.repository.CicEventoRepository;
import com.lmoving.intranet.user.UserRepository;

@Service
public class CicEventoService {

    private static final Set<String> ESTADOS = Set.of("BORRADOR", "PUBLICADO", "ARCHIVADO");

    private final CicEventoRepository repository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public CicEventoService(CicEventoRepository repository, UserRepository userRepository,
            AuditLogService auditLogService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CicEventoResponse> publicados() {
        LocalDateTime ahora = LocalDateTime.now();
        return repository.findByEstadoOrderByFechaInicioAsc("PUBLICADO").stream()
                .filter(e -> !e.getFechaFin().isBefore(ahora))
                .map(CicEventoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CicEventoResponse> administracion() {
        return repository.findAllByOrderByFechaInicioAsc().stream()
                .map(CicEventoResponse::from)
                .toList();
    }

    @Transactional
    public CicEventoResponse crear(String titulo, String descripcion, LocalDateTime inicio,
            LocalDateTime fin, String ubicacion, String url, String username) {
        validar(titulo, inicio, fin, ubicacion, url);
        CicEvento evento = new CicEvento();
        aplicar(evento, titulo, descripcion, inicio, fin, ubicacion, url);
        evento.setEstado("BORRADOR");
        evento.setCreadoPor(userRepository.findById(username)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe")));
        CicEvento guardado = repository.save(evento);
        auditLogService.registrar("CIC", "CIC_EVENTO", guardado.getId(), "CREATED",
                "Se creó el evento " + guardado.getTitulo(), null, resumen(guardado));
        return CicEventoResponse.from(guardado);
    }

    @Transactional
    public CicEventoResponse actualizar(Long id, String titulo, String descripcion,
            LocalDateTime inicio, LocalDateTime fin, String ubicacion, String url) {
        validar(titulo, inicio, fin, ubicacion, url);
        CicEvento evento = obtener(id);
        String anterior = resumen(evento);
        aplicar(evento, titulo, descripcion, inicio, fin, ubicacion, url);
        CicEvento guardado = repository.save(evento);
        auditLogService.registrar("CIC", "CIC_EVENTO", guardado.getId(), "UPDATED",
                "Se actualizó el evento " + guardado.getTitulo(), anterior, resumen(guardado));
        return CicEventoResponse.from(guardado);
    }

    @Transactional
    public CicEventoResponse cambiarEstado(Long id, String nuevoEstado) {
        if (nuevoEstado == null || !ESTADOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado inválido");
        }
        CicEvento evento = obtener(id);
        String anterior = evento.getEstado();
        if (anterior.equals(nuevoEstado)) return CicEventoResponse.from(evento);
        evento.setEstado(nuevoEstado);
        if ("PUBLICADO".equals(nuevoEstado) && !"PUBLICADO".equals(anterior)) {
            evento.setPublicadoEn(LocalDateTime.now());
        }
        if ("BORRADOR".equals(nuevoEstado)) evento.setPublicadoEn(null);
        CicEvento guardado = repository.save(evento);
        auditLogService.registrar("CIC", "CIC_EVENTO", guardado.getId(), "STATUS_CHANGED",
                "Estado del evento " + guardado.getTitulo() + " cambiado", anterior, nuevoEstado);
        return CicEventoResponse.from(guardado);
    }

    private CicEvento obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el evento"));
    }

    private void aplicar(CicEvento evento, String titulo, String descripcion,
            LocalDateTime inicio, LocalDateTime fin, String ubicacion, String url) {
        evento.setTitulo(titulo.trim());
        evento.setDescripcion(vacio(descripcion));
        evento.setFechaInicio(inicio);
        evento.setFechaFin(fin);
        evento.setUbicacion(vacio(ubicacion));
        evento.setUrl(vacio(url));
    }

    private void validar(String titulo, LocalDateTime inicio, LocalDateTime fin,
            String ubicacion, String url) {
        if (titulo == null || titulo.isBlank() || titulo.trim().length() > 200)
            throw new IllegalArgumentException("El título es obligatorio y no debe superar 200 caracteres");
        if (inicio == null || fin == null)
            throw new IllegalArgumentException("Las fechas de inicio y fin son obligatorias");
        if (fin.isBefore(inicio))
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio");
        if (ubicacion != null && ubicacion.length() > 200)
            throw new IllegalArgumentException("La ubicación no debe superar 200 caracteres");
        if (url != null && !url.isBlank()) {
            if (url.length() > 1000 || !(url.startsWith("https://") || url.startsWith("http://")))
                throw new IllegalArgumentException("El enlace debe ser una URL http o https válida");
        }
    }

    private String vacio(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private String resumen(CicEvento evento) {
        return "titulo=" + evento.getTitulo() + "; inicio=" + evento.getFechaInicio()
                + "; fin=" + evento.getFechaFin() + "; estado=" + evento.getEstado();
    }
}
