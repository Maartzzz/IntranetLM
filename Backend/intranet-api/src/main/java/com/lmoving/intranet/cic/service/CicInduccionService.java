package com.lmoving.intranet.cic.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.lmoving.intranet.cic.CicInduccion;
import com.lmoving.intranet.cic.CicInduccionRegistro;
import com.lmoving.intranet.cic.dto.CicInduccionMiRegistroResponse;
import com.lmoving.intranet.cic.dto.CicInduccionReporteResponse;
import com.lmoving.intranet.cic.dto.CicInduccionResponse;
import com.lmoving.intranet.cic.repository.CicInduccionRegistroRepository;
import com.lmoving.intranet.cic.repository.CicInduccionRepository;
import com.lmoving.intranet.user.User;
import com.lmoving.intranet.user.UserRepository;

@Service
public class CicInduccionService {

    private static final Set<String> ESTADOS = Set.of("BORRADOR", "PUBLICADO", "ARCHIVADO");
    private static final double UMBRAL_VISTA = 0.75d;

    private final CicInduccionRepository induccionRepository;
    private final CicInduccionRegistroRepository registroRepository;
    private final UserRepository userRepository;
    private final CicInduccionFileStorageService storageService;

    public CicInduccionService(
            CicInduccionRepository induccionRepository,
            CicInduccionRegistroRepository registroRepository,
            UserRepository userRepository,
            CicInduccionFileStorageService storageService) {
        this.induccionRepository = induccionRepository;
        this.registroRepository = registroRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
    }

    @Transactional(readOnly = true)
    public List<CicInduccionResponse> publicados() {
        return induccionRepository.findByEstadoOrderByPublicadoEnDesc("PUBLICADO")
                .stream().map(CicInduccionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CicInduccionResponse> administracion() {
        return induccionRepository.findAllByOrderByCreadoEnDesc()
                .stream().map(CicInduccionResponse::from).toList();
    }

    @Transactional
    public CicInduccionResponse crear(String titulo, String descripcion, MultipartFile archivo, String username) {
        validarTexto(titulo, descripcion);
        String ruta = storageService.store(archivo);
        try {
            CicInduccion induccion = new CicInduccion();
            induccion.setTitulo(titulo.trim());
            induccion.setDescripcion(vacio(descripcion));
            induccion.setNombreArchivo(archivo.getOriginalFilename());
            induccion.setRutaArchivo(ruta);
            induccion.setTipoMime(determinarMime(ruta, archivo.getContentType()));
            induccion.setTamanoBytes(archivo.getSize());
            induccion.setEstado("BORRADOR");
            induccion.setCreadoPor(userRepository.findById(username)
                    .orElseThrow(() -> new IllegalArgumentException("El usuario no existe")));
            return CicInduccionResponse.from(induccionRepository.save(induccion));
        } catch (RuntimeException e) {
            storageService.delete(ruta);
            throw e;
        }
    }

    @Transactional
    public CicInduccionResponse actualizar(Long id, String titulo, String descripcion) {
        validarTexto(titulo, descripcion);
        CicInduccion induccion = obtener(id);
        induccion.setTitulo(titulo.trim());
        induccion.setDescripcion(vacio(descripcion));
        return CicInduccionResponse.from(induccionRepository.save(induccion));
    }

    @Transactional
    public CicInduccionResponse cambiarEstado(Long id, String estado) {
        if (estado == null || !ESTADOS.contains(estado)) {
            throw new IllegalArgumentException("Estado de inducción inválido");
        }
        CicInduccion induccion = obtener(id);
        String anterior = induccion.getEstado();
        if (anterior.equals(estado))
            return CicInduccionResponse.from(induccion);
        induccion.setEstado(estado);
        if ("PUBLICADO".equals(estado) && !"PUBLICADO".equals(anterior)) {
            induccion.setPublicadoEn(LocalDateTime.now());
        }
        if ("BORRADOR".equals(estado))
            induccion.setPublicadoEn(null);
        return CicInduccionResponse.from(induccionRepository.save(induccion));
    }

    @Transactional(readOnly = true)
    public Resource obtenerVideoPublicado(Long id) {
        CicInduccion induccion = obtener(id);
        if (!"PUBLICADO".equals(induccion.getEstado())) {
            throw new IllegalArgumentException("La inducción no está publicada");
        }
        return storageService.load(induccion.getRutaArchivo());
    }

    @Transactional
    public CicInduccionMiRegistroResponse marcarRevisada(Long id, String username) {
        CicInduccion induccion = obtenerPublicado(id);
        CicInduccionRegistro registro = obtenerOCrearRegistro(induccion, username);
        if (registro.getRevisadaEn() == null) {
            registro.setRevisadaEn(LocalDateTime.now());
        }
        return CicInduccionMiRegistroResponse.from(registroRepository.save(registro));
    }

    @Transactional(readOnly = true)
    public CicInduccionMiRegistroResponse miRegistro(Long id, String username) {
        obtenerPublicado(id);
        return registroRepository.findByInduccionIdAndUsuarioUsername(id, username)
                .map(CicInduccionMiRegistroResponse::from)
                .orElse(new CicInduccionMiRegistroResponse(id, null, null, 0, null, false, false));
    }

    @Transactional
    public CicInduccionMiRegistroResponse actualizarProgreso(
            Long id, String username, Integer duracionSegundos, Integer segundosVisualizados) {
        CicInduccion induccion = obtenerPublicado(id);
        if (duracionSegundos == null || duracionSegundos < 1 || duracionSegundos > 86400) {
            throw new IllegalArgumentException("La duración del video no es válida");
        }
        if (segundosVisualizados == null || segundosVisualizados < 0) {
            throw new IllegalArgumentException("El progreso de reproducción no es válido");
        }

        if (induccion.getDuracionSegundos() == null) {
            induccion.setDuracionSegundos(duracionSegundos);
            induccionRepository.save(induccion);
        }
        int duracion = induccion.getDuracionSegundos();

        CicInduccionRegistro registro = obtenerOCrearRegistro(induccion, username);
        if (registro.getRevisadaEn() == null) {
            registro.setRevisadaEn(LocalDateTime.now());
        }
        if (registro.getDuracionSegundos() == null) {
            registro.setDuracionSegundos(duracion);
        }
        int progresoSeguro = Math.min(segundosVisualizados, duracion);
        int progresoAnterior = registro.getSegundosVisualizados() == null ? 0 : registro.getSegundosVisualizados();
        registro.setSegundosVisualizados(Math.max(progresoAnterior, progresoSeguro));

        int minimoParaVista = (int) Math.ceil(duracion * UMBRAL_VISTA);
        if (registro.getVistaEn() == null && registro.getSegundosVisualizados() >= minimoParaVista) {
            registro.setVistaEn(LocalDateTime.now());
        }

        return CicInduccionMiRegistroResponse.from(registroRepository.save(registro));
    }

    @Transactional(readOnly = true)
    public List<CicInduccionReporteResponse> reporte(Long id) {
        CicInduccion induccion = obtener(id);
        Map<String, CicInduccionRegistro> registros = registroRepository.findAllByInduccionId(id)
                .stream().collect(Collectors.toMap(
                        r -> r.getUsuario().getUsername(),
                        Function.identity(),
                        (a, b) -> a));

        return userRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc().stream()
                .map(usuario -> convertirReporte(induccion, usuario, registros.get(usuario.getUsername())))
                .toList();
    }

    private CicInduccionReporteResponse convertirReporte(
            CicInduccion induccion, User usuario, CicInduccionRegistro registro) {
        String nombre = (usuario.getFirstName() + " " + usuario.getLastName()).trim();
        return new CicInduccionReporteResponse(
                induccion.getId(),
                usuario.getUsername(),
                nombre,
                registro == null ? null : registro.getRevisadaEn(),
                registro == null ? null : registro.getVistaEn(),
                registro == null ? 0 : registro.getSegundosVisualizados(),
                registro == null ? null : registro.getDuracionSegundos(),
                registro != null && registro.getRevisadaEn() != null,
                registro != null && registro.getVistaEn() != null);
    }

    private CicInduccionRegistro obtenerOCrearRegistro(CicInduccion induccion, String username) {
        return registroRepository.findByInduccionIdAndUsuarioUsername(induccion.getId(), username)
                .orElseGet(() -> {
                    CicInduccionRegistro nuevo = new CicInduccionRegistro();
                    nuevo.setInduccion(induccion);
                    nuevo.setUsuario(userRepository.findById(username)
                            .orElseThrow(() -> new IllegalArgumentException("El usuario no existe")));
                    nuevo.setSegundosVisualizados(0);
                    return nuevo;
                });
    }

    private CicInduccion obtenerPublicado(Long id) {
        CicInduccion induccion = obtener(id);
        if (!"PUBLICADO".equals(induccion.getEstado())) {
            throw new IllegalArgumentException("La inducción no está disponible");
        }
        return induccion;
    }

    private CicInduccion obtener(Long id) {
        return induccionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la inducción"));
    }

    private void validarTexto(String titulo, String descripcion) {
        if (titulo == null || titulo.isBlank() || titulo.trim().length() > 200) {
            throw new IllegalArgumentException("El título es obligatorio y no debe superar 200 caracteres");
        }
        if (descripcion != null && descripcion.length() > 5000) {
            throw new IllegalArgumentException("La descripción no debe superar los 5000 caracteres");
        }
    }

    private String vacio(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private String determinarMime(String ruta, String mime) {
        if (mime != null && mime.toLowerCase().startsWith("video/"))
            return mime;
        String lower = ruta.toLowerCase();
        if (lower.endsWith(".webm"))
            return "video/webm";
        if (lower.endsWith(".ogv"))
            return "video/ogg";
        return "video/mp4";
    }
}
