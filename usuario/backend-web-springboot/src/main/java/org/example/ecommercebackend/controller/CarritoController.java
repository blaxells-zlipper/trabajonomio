package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.CarritoItem;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.CarritoRepository;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/carrito")
@CrossOrigin(origins = "*")
public class CarritoController {

    private static final String MENSAJE = "mensaje";

    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;

    public CarritoController(CarritoRepository carritoRepository,
                             ProductoRepository productoRepository) {
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
    }

    @GetMapping("/{usuarioId}")
    public List<CarritoItem> obtener(@PathVariable Long usuarioId) {
        return carritoRepository.findByUsuarioId(usuarioId);
    }

    @PostMapping("/agregar")
    public ResponseEntity<?> agregar(@RequestBody Map<String, Long> body) {
        Long usuarioId  = body.get("usuarioId");
        Long productoId = body.get("productoId");

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        Optional<CarritoItem> existente = carritoRepository
                .findByUsuarioIdAndProductoId(usuarioId, productoId);

        if (existente.isPresent()) {
            CarritoItem item = existente.get();
            item.setCantidad(item.getCantidad() + 1);
            carritoRepository.save(item);
            return ResponseEntity.ok(Map.of(MENSAJE, "Cantidad actualizada"));
        }

        CarritoItem item = new CarritoItem();
        item.setUsuarioId(usuarioId);
        item.setProducto(producto);
        item.setCantidad(1);
        carritoRepository.save(item);

        return ResponseEntity.ok(Map.of(MENSAJE, "Producto agregado al carrito"));
    }

    @PutMapping("/actualizar/{itemId}")
    public ResponseEntity<?> actualizar(@PathVariable Long itemId,
                                        @RequestBody Map<String, Integer> body) {
        Integer cantidad = body.get("cantidad");

        CarritoItem item = carritoRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item no encontrado"));

        if (cantidad <= 0) {
            carritoRepository.delete(item);
            return ResponseEntity.ok(Map.of(MENSAJE, "Producto eliminado del carrito"));
        }

        item.setCantidad(cantidad);
        carritoRepository.save(item);
        return ResponseEntity.ok(Map.of(MENSAJE, "Cantidad actualizada"));
    }

    @DeleteMapping("/eliminar/{itemId}")
    public ResponseEntity<?> eliminar(@PathVariable Long itemId) {
        carritoRepository.deleteById(itemId);
        return ResponseEntity.ok(Map.of(MENSAJE, "Producto eliminado del carrito"));
    }
}