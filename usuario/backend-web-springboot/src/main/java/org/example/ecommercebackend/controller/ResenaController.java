package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.model.Resena;
import org.example.ecommercebackend.model.Usuario;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.example.ecommercebackend.repository.ResenaRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/resenas")
@CrossOrigin(origins = "*")
public class ResenaController {
    private static final String ERROR = "error";

    private final ResenaRepository    resenaRepository;
    private final ProductoRepository  productoRepository;
    private final UsuarioRepository   usuarioRepository;

    public ResenaController(ResenaRepository resenaRepository,
                            ProductoRepository productoRepository,
                            UsuarioRepository usuarioRepository) {
        this.resenaRepository   = resenaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository  = usuarioRepository;
    }

    private Map<String, Object> toDTO(Resena r) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id",           r.getId());
        dto.put("titulo",       r.getTitulo());
        dto.put("comentario",   r.getComentario());
        dto.put("calificacion", r.getCalificacion());
        dto.put("fechaCreacion",
                r.getFechaCreacion()
                        .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        Map<String, Object> usuarioDTO = new LinkedHashMap<>();
        usuarioDTO.put("id",     r.getUsuario().getId());
        usuarioDTO.put("nombre", r.getUsuario().getNombre()
                + " " + r.getUsuario().getApellidos());
        dto.put("usuario", usuarioDTO);

        return dto;
    }

    @GetMapping("/producto/{productoId}")
    public ResponseEntity<?> listarPorProducto(@PathVariable Long productoId) {
        if (!productoRepository.existsById(productoId)) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(ERROR, "Producto no encontrado"));
        }

        List<Resena> resenas = resenaRepository.findByProductoId(productoId);
        Double promedio      = resenaRepository.promedioCalificacion(productoId);

        List<Map<String, Object>> lista = resenas.stream()
                .map(this::toDTO)
                .toList();

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("promedio",     Math.round(promedio * 10.0) / 10.0);
        respuesta.put("totalResenas", lista.size());
        respuesta.put("resenas",      lista);

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/producto/{productoId}")
    public ResponseEntity<?> crear(@PathVariable Long productoId,
                                   @RequestBody Map<String, Object> body) {

        Producto producto = productoRepository.findById(productoId).orElse(null);
        if (producto == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(ERROR, "Producto no encontrado"));
        }

        Object usuarioIdRaw = body.get("usuarioId");
        if (usuarioIdRaw == null) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of(ERROR, "El campo 'usuarioId' es obligatorio"));
        }
        Long usuarioId = Long.valueOf(usuarioIdRaw.toString());
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(ERROR, "Usuario no encontrado"));
        }

        boolean yaReseno = resenaRepository
                .findByProductoIdAndUsuarioId(productoId, usuarioId)
                .isPresent();
        if (yaReseno) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(ERROR, "Ya dejaste una reseña para este producto"));
        }

        Object calRaw = body.get("calificacion");
        if (calRaw == null) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of(ERROR, "La calificación es obligatoria"));
        }
        int calificacion = Integer.parseInt(calRaw.toString());
        if (calificacion < 1 || calificacion > 5) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of(ERROR, "La calificación debe ser entre 1 y 5"));
        }

        String titulo     = body.getOrDefault("titulo",     "").toString().trim();
        String comentario = body.getOrDefault("comentario", "").toString().trim();
        if (titulo.isEmpty() || comentario.isEmpty()) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of(ERROR, "El título y comentario son obligatorios"));
        }

        Resena resena = new Resena();
        resena.setProducto(producto);
        resena.setUsuario(usuario);
        resena.setTitulo(titulo);
        resena.setComentario(comentario);
        resena.setCalificacion(calificacion);
        resena.setFechaCreacion(LocalDateTime.now());

        resenaRepository.save(resena);

        Double nuevoPromedio = resenaRepository.promedioCalificacion(productoId);
        int    totalResenas  = resenaRepository.findByProductoId(productoId).size();

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje",       "Reseña publicada correctamente");
        respuesta.put("nuevoPromedio", Math.round(nuevoPromedio * 10.0) / 10.0);
        respuesta.put("totalResenas",  totalResenas);

        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }
}