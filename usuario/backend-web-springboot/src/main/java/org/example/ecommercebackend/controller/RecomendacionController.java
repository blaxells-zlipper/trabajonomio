package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.ConfigRecomendacion;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.model.ProductoVisita;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.example.ecommercebackend.repository.ProductoVisitaRepository;
import org.example.ecommercebackend.service.RecomendacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/recomendaciones")
@CrossOrigin(origins = "*")
public class RecomendacionController {
    private static final String ERROR = "error";

    private final RecomendacionService recomendacionService;
    private final ProductoVisitaRepository visitaRepository;
    private final ProductoRepository productoRepository;

    public RecomendacionController(
            RecomendacionService recomendacionService,
            ProductoVisitaRepository visitaRepository,
            ProductoRepository productoRepository) {
        this.recomendacionService = recomendacionService;
        this.visitaRepository     = visitaRepository;
        this.productoRepository   = productoRepository;
    }


    /**
     * GET /recomendaciones?usuarioId=5
     * Devuelve los productos recomendados para el usuario.
     * Si usuarioId es null o 0, devuelve productos populares (usuario nuevo).
     */
    @GetMapping
    public ResponseEntity<List<Producto>> obtenerRecomendaciones(
            @RequestParam(required = false) Long usuarioId) {
        List<Producto> productos = recomendacionService.recomendar(usuarioId);
        return ResponseEntity.ok(productos);
    }

    /**
     * POST /recomendaciones/visita
     * Body: { "usuarioId": 5, "productoId": 12 }
     * Registra que el usuario visitó el detalle de un producto.
     * Se llama desde DetalleProducto.jsx al abrir el modal.
     * Solo registra si el usuario está autenticado.
     */
    @PostMapping("/visita")
    public ResponseEntity<?> registrarVisita(@RequestBody Map<String, Long> body) {
        Long usuarioId  = body.get("usuarioId");
        Long productoId = body.get("productoId");

        if (usuarioId == null || productoId == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "usuarioId y productoId son requeridos"));
        }

        Producto producto = productoRepository.findById(productoId)
                .orElse(null);
        if (producto == null) {
            return ResponseEntity.notFound().build();
        }

        ProductoVisita visita = new ProductoVisita(usuarioId, producto);
        visitaRepository.save(visita);

        return ResponseEntity.ok(Map.of("mensaje", "Visita registrada"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HU-19: Configuración del motor (solo admin)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * GET /recomendaciones/config
     * Devuelve la configuración actual del motor.
     */
    @GetMapping("/config")
    public ResponseEntity<ConfigRecomendacion> obtenerConfig() {
        return ResponseEntity.ok(recomendacionService.obtenerConfig());
    }

    /**
     * PUT /recomendaciones/config
     * Body: ConfigRecomendacion JSON
     * Actualiza la configuración. Cambios se aplican de inmediato (sin reiniciar).
     */
    @PutMapping("/config")
    public ResponseEntity<?> actualizarConfig(@RequestBody ConfigRecomendacion config) {
        // Validar pesos
        int totalPesos = nvl(config.getPesoPedidos())
                + nvl(config.getPesoFavoritos())
                + nvl(config.getPesoVisitas())
                + nvl(config.getPesoResenas());

        if (totalPesos == 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La suma de pesos no puede ser 0"));
        }
        if (nvl(config.getCantidadResultados()) < 5) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La cantidad de resultados debe ser al menos 5"));
        }

        ConfigRecomendacion guardada = recomendacionService.guardarConfig(config);
        return ResponseEntity.ok(guardada);
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }
}