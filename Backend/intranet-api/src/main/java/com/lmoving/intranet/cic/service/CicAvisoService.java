package com.lmoving.intranet.cic.service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lmoving.intranet.audit.AuditLogService;
import com.lmoving.intranet.cic.CicAviso;
import com.lmoving.intranet.cic.dto.CicAvisoResponse;
import com.lmoving.intranet.cic.repository.CicAvisoRepository;
import com.lmoving.intranet.user.UserRepository;
@Service
public class CicAvisoService {
 private final CicAvisoRepository repo; private final UserRepository users; private final AuditLogService audit;
 private final CicFileStorageService fileStorage;
 public CicAvisoService(CicAvisoRepository repo,UserRepository users,AuditLogService audit,CicFileStorageService fileStorage){
  this.repo=repo;this.users=users;this.audit=audit;this.fileStorage=fileStorage;
 }
 @Transactional(readOnly=true) public List<CicAvisoResponse> publicados(){
  LocalDateTime now=LocalDateTime.now();
  return repo.findByEstadoOrderByPublicadoEnDesc("PUBLICADO").stream()
   .filter(a->a.getVigenteDesde()==null||!a.getVigenteDesde().isAfter(now))
   .filter(a->a.getVigenteHasta()==null||!a.getVigenteHasta().isBefore(now))
   .map(CicAvisoResponse::from).toList();
 }
 @Transactional(readOnly=true) public List<CicAvisoResponse> admin(){return repo.findAllByOrderByCreadoEnDesc().stream().map(CicAvisoResponse::from).toList();}
 @Transactional public CicAvisoResponse crear(String titulo,String resumen,String contenido,String prioridad,LocalDateTime desde,LocalDateTime hasta,String username){
  validar(titulo,resumen,contenido,prioridad,desde,hasta);
  CicAviso a=new CicAviso(); a.setTitulo(titulo.trim()); a.setResumen(vacio(resumen)); a.setContenido(contenido.trim()); a.setPrioridad(prioridad);
  a.setVigenteDesde(desde); a.setVigenteHasta(hasta); a.setCreadoPor(users.findById(username).orElseThrow(()->new IllegalArgumentException("El usuario no existe")));
  CicAviso saved=repo.save(a); audit.registrar("CIC","CIC_AVISO",saved.getId(),"CREATED","Se creó el aviso "+saved.getTitulo(),null,saved.getEstado()); return CicAvisoResponse.from(saved);
 }
 @Transactional
 public CicAvisoResponse crearSoloImagen(MultipartFile imagen,LocalDateTime desde,LocalDateTime hasta,String username){
  validarImagen(imagen);
  if(desde!=null&&hasta!=null&&hasta.isBefore(desde))
   throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial");
  String mime=imagen.getContentType();
  var creador=users.findById(username).orElseThrow(()->new IllegalArgumentException("El usuario no existe"));
  String archivo=fileStorage.store(imagen);
  CicAviso a=new CicAviso();
  a.setTitulo("Aviso gráfico");
  a.setResumen(null);
  a.setContenido("");
  a.setPrioridad("NORMAL");
  a.setVigenteDesde(desde);
  a.setVigenteHasta(hasta);
  a.setImagenArchivo(archivo);
  a.setImagenMime(mime);
  a.setImagenTamanoBytes(imagen.getSize());
  a.setCreadoPor(creador);
  CicAviso saved=repo.save(a);
  audit.registrar("CIC","CIC_AVISO",saved.getId(),"CREATED","Se creó un aviso gráfico",null,saved.getEstado());
  return CicAvisoResponse.from(saved);
 }

 @Transactional(readOnly=true)
 public Resource imagenPublicada(Long id){
  CicAviso aviso=repo.findById(id).orElseThrow(()->new IllegalArgumentException("No se encontró el aviso"));
  if(!"PUBLICADO".equals(aviso.getEstado())||aviso.getImagenArchivo()==null||!estaVigente(aviso))
   throw new IllegalArgumentException("La imagen del aviso no está disponible");
  return fileStorage.load(aviso.getImagenArchivo());
 }

 @Transactional(readOnly=true)
 public String mimeImagenPublicada(Long id){
  CicAviso aviso=repo.findById(id).orElseThrow(()->new IllegalArgumentException("No se encontró el aviso"));
  if(!"PUBLICADO".equals(aviso.getEstado())||aviso.getImagenArchivo()==null||!estaVigente(aviso))
   throw new IllegalArgumentException("La imagen del aviso no está disponible");
  return aviso.getImagenMime();
 }

 private boolean estaVigente(CicAviso aviso){
  LocalDateTime now=LocalDateTime.now();
  return (aviso.getVigenteDesde()==null||!aviso.getVigenteDesde().isAfter(now))
   &&(aviso.getVigenteHasta()==null||!aviso.getVigenteHasta().isBefore(now));
 }

 private void validarImagen(MultipartFile imagen){
  if(imagen==null||imagen.isEmpty()) throw new IllegalArgumentException("Selecciona una imagen");
  if(imagen.getSize()>5L*1024*1024) throw new IllegalArgumentException("La imagen no debe superar los 5 MB");
  String mime=imagen.getContentType();
  if(mime==null||!List.of("image/jpeg","image/png","image/gif").contains(mime.toLowerCase(Locale.ROOT)))
   throw new IllegalArgumentException("Formato no permitido. Usa JPG, PNG o GIF");
  try(ImageInputStream input=ImageIO.createImageInputStream(imagen.getInputStream())){
   if(input==null) throw new IllegalArgumentException("El archivo no es una imagen válida");
   Iterator<ImageReader> readers=ImageIO.getImageReaders(input);
   if(!readers.hasNext()) throw new IllegalArgumentException("El archivo no es una imagen válida");
   ImageReader reader=readers.next();
   try {
    reader.setInput(input,true,true);
    String formato=reader.getFormatName().toLowerCase(Locale.ROOT);
    boolean formatoValido=("image/jpeg".equalsIgnoreCase(mime)&&(formato.equals("jpeg")||formato.equals("jpg")))
      ||("image/png".equalsIgnoreCase(mime)&&formato.equals("png"))
      ||("image/gif".equalsIgnoreCase(mime)&&formato.equals("gif"));
    if(!formatoValido) throw new IllegalArgumentException("El formato real de la imagen no coincide con el archivo");
    int ancho=reader.getWidth(0);
    int alto=reader.getHeight(0);
    if(ancho>8000||alto>8000||(long)ancho*alto>40000000L)
     throw new IllegalArgumentException("La imagen supera las dimensiones permitidas");
    reader.read(0);
   } finally {
    reader.dispose();
   }
  } catch(IOException e){
   throw new IllegalArgumentException("No se pudo leer la imagen");
  }
 }

 @Transactional public CicAvisoResponse estado(Long id,String estado){
  if(!List.of("BORRADOR","PUBLICADO","ARCHIVADO").contains(estado)) throw new IllegalArgumentException("Estado inválido");
  CicAviso a=repo.findById(id).orElseThrow(()->new IllegalArgumentException("No se encontró el aviso"));
  String old=a.getEstado(); a.setEstado(estado);
  if("PUBLICADO".equals(estado)&&!"PUBLICADO".equals(old)) a.setPublicadoEn(LocalDateTime.now());
  if("BORRADOR".equals(estado)) a.setPublicadoEn(null);
  CicAviso saved=repo.save(a); audit.registrar("CIC","CIC_AVISO",id,"STATUS_CHANGED","Estado del aviso "+saved.getTitulo()+" cambiado",old,estado);
  return CicAvisoResponse.from(saved);
 }
 private void validar(String t,String r,String c,String p,LocalDateTime d,LocalDateTime h){
  if(t==null||t.isBlank()||t.trim().length()>200) throw new IllegalArgumentException("El título es obligatorio y no debe superar 200 caracteres");
  if(c==null||c.isBlank()) throw new IllegalArgumentException("El contenido es obligatorio");
  if(r!=null&&r.length()>500) throw new IllegalArgumentException("El resumen no debe superar 500 caracteres");
  if(!List.of("NORMAL","IMPORTANTE","URGENTE").contains(p)) throw new IllegalArgumentException("Prioridad inválida");
  if(d!=null&&h!=null&&h.isBefore(d)) throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial");
 }
 private String vacio(String s){return s==null||s.isBlank()?null:s.trim();}
}
