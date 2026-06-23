package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Cupon;
import org.example.ecommercebackend.repository.CuponRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/cupones")
@CrossOrigin(origins = "*")
public class CuponController {

    private static final String ERROR = "error";
    private static final String MENSAJE = "mensaje";
    private static final String CODIGO = "codigo";
    private static final String PORCENTAJE = "porcentaje";
    private static final String DESCRIPCION = "descripcion";
    private static final String FECHA_INICIO = "fechaInicio";
    private static final String FECHA_EXPIRACION = "fechaExpiracion";
    private static final String LIMITE_USOS = "limiteUsos";

    private final CuponRepository cuponRepository;

    public CuponController(CuponRepository cuponRepository) {
        this.cuponRepository = cuponRepository;
    }

    @PostMapping("/validar")
    public ResponseEntity<?> validarCupon(@RequestBody Map<String, String> body) {

        String codigoRaw = body.get(CODIGO);
        if (codigoRaw == null || codigoRaw.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El código del cupón es requerido"));
        }

        String codigo = normalizarCodigo(codigoRaw);
        Optional<Cupon> opt = cuponRepository.findByCodigo(codigo);

        if (opt.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El cupón ingresado no existe"));
        }

        Cupon cupon = opt.get();
        LocalDateTime ahora = LocalDateTime.now();

        if (!Boolean.TRUE.equals(cupon.getActivo())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Este cupón no está disponible"));
        }

        if (ahora.isAfter(cupon.getFechaExpiracion())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Este cupón ha vencido"));
        }

        if (ahora.isBefore(cupon.getFechaInicio())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Este cupón aún no está vigente"));
        }

        if (cupon.getLimiteUsos() != null && cupon.getVecesUsado() >= cupon.getLimiteUsos()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Este cupón ya fue usado el máximo de veces permitido"));
        }

        return ResponseEntity.ok(Map.of(
                "valido", true,
                CODIGO, cupon.getCodigo(),
                PORCENTAJE, cupon.getPorcentaje(),
                DESCRIPCION, cupon.getDescripcion() != null ? cupon.getDescripcion() : ""
        ));
    }

    @GetMapping("/admin")
    public ResponseEntity<?> listarTodos(@RequestParam(required = false) Boolean activo) {
        List<Cupon> lista = (activo != null)
                ? cuponRepository.findByActivoOrderByFechaCreacionDesc(activo)
                : cuponRepository.findAll();

        return ResponseEntity.ok(lista);
    }

    @PostMapping("/admin")
    public ResponseEntity<?> crear(@RequestBody Map<String, Object> body) {

        if (!body.containsKey(CODIGO) || !body.containsKey(PORCENTAJE)
                || !body.containsKey(FECHA_INICIO) || !body.containsKey(FECHA_EXPIRACION)) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Campos requeridos: codigo, porcentaje, fechaInicio, fechaExpiracion"));
        }

        String codigo = normalizarCodigo(body.get(CODIGO).toString());

        if (cuponRepository.findByCodigo(codigo).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Ya existe un cupón con el código: " + codigo));
        }

        Integer porcentaje = convertirPorcentaje(body.get(PORCENTAJE));
        if (porcentaje == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El porcentaje debe ser un número entero"));
        }

        if (!porcentajeValido(porcentaje)) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El porcentaje debe estar entre 1 y 100"));
        }

        LocalDateTime fechaInicio;
        LocalDateTime fechaExpiracion;

        try {
            fechaInicio = LocalDateTime.parse(body.get(FECHA_INICIO).toString());
            fechaExpiracion = LocalDateTime.parse(body.get(FECHA_EXPIRACION).toString());
        } catch (DateTimeParseException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Formato de fecha inválido. Usa: yyyy-MM-ddTHH:mm:ss"));
        }

        if (!fechaExpiracion.isAfter(fechaInicio)) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La fecha de expiración debe ser posterior a la de inicio"));
        }

        Cupon cupon = new Cupon();
        cupon.setCodigo(codigo);
        cupon.setPorcentaje(porcentaje);
        cupon.setFechaInicio(fechaInicio);
        cupon.setFechaExpiracion(fechaExpiracion);
        cupon.setActivo(true);
        cupon.setVecesUsado(0);
        cupon.setFechaCreacion(LocalDateTime.now());

        if (body.containsKey(DESCRIPCION)) {
            cupon.setDescripcion(body.get(DESCRIPCION).toString());
        }

        if (body.containsKey(LIMITE_USOS) && body.get(LIMITE_USOS) != null) {
            Integer limiteUsos = convertirEntero(body.get(LIMITE_USOS));
            if (limiteUsos == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(ERROR, "El límite de usos debe ser un número entero"));
            }
            cupon.setLimiteUsos(limiteUsos);
        }

        Cupon guardado = cuponRepository.save(cupon);
        return ResponseEntity.ok(guardado);
    }

    @PutMapping("/admin/{id}")
    public ResponseEntity<?> editar(@PathVariable Long id,
                                    @RequestBody Map<String, Object> body) {
        Optional<Cupon> opt = cuponRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Cupon cupon = opt.get();

        if (body.containsKey(CODIGO)) {
            String nuevoCodigo = normalizarCodigo(body.get(CODIGO).toString());
            Optional<Cupon> existente = cuponRepository.findByCodigo(nuevoCodigo);

            if (existente.isPresent() && !existente.get().getId().equals(id)) {
                return ResponseEntity.badRequest()
                        .body(Map.of(ERROR, "Ya existe un cupón con el código: " + nuevoCodigo));
            }

            cupon.setCodigo(nuevoCodigo);
        }

        if (body.containsKey(PORCENTAJE)) {
            Integer porcentaje = convertirPorcentaje(body.get(PORCENTAJE));
            if (porcentaje == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(ERROR, "El porcentaje debe ser un número entero"));
            }

            if (!porcentajeValido(porcentaje)) {
                return ResponseEntity.badRequest()
                        .body(Map.of(ERROR, "El porcentaje debe estar entre 1 y 100"));
            }

            cupon.setPorcentaje(porcentaje);
        }

        if (body.containsKey(FECHA_INICIO)) {
            cupon.setFechaInicio(LocalDateTime.parse(body.get(FECHA_INICIO).toString()));
        }

        if (body.containsKey(FECHA_EXPIRACION)) {
            cupon.setFechaExpiracion(LocalDateTime.parse(body.get(FECHA_EXPIRACION).toString()));
        }

        if (body.containsKey(DESCRIPCION)) {
            cupon.setDescripcion(body.get(DESCRIPCION).toString());
        }

        if (body.containsKey(LIMITE_USOS)) {
            cupon.setLimiteUsos(body.get(LIMITE_USOS) == null
                    ? null
                    : Integer.parseInt(body.get(LIMITE_USOS).toString()));
        }

        return ResponseEntity.ok(cuponRepository.save(cupon));
    }

    @PatchMapping("/admin/{id}/toggle")
    public ResponseEntity<?> toggleActivo(@PathVariable Long id) {
        Optional<Cupon> opt = cuponRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Cupon cupon = opt.get();
        cupon.setActivo(!Boolean.TRUE.equals(cupon.getActivo()));
        cuponRepository.save(cupon);

        return ResponseEntity.ok(Map.of(
                MENSAJE, cupon.getActivo() ? "Cupón activado" : "Cupón desactivado",
                "activo", cupon.getActivo()
        ));
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        if (!cuponRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        cuponRepository.deleteById(id);
        return ResponseEntity.ok(Map.of(MENSAJE, "Cupón eliminado correctamente"));
    }

    private String normalizarCodigo(String codigo) {
        return codigo.toUpperCase().trim();
    }

    private Integer convertirPorcentaje(Object valor) {
        return convertirEntero(valor);
    }

    private Integer convertirEntero(Object valor) {
        try {
            return Integer.parseInt(valor.toString());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean porcentajeValido(int porcentaje) {
        return porcentaje >= 1 && porcentaje <= 100;
    }
}