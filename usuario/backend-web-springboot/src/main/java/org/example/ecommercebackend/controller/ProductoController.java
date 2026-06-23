package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;

    @GetMapping("/productos")
    public List<Producto> listar() {
        return productoRepository.findByDisponibleTrue();
    }

    @GetMapping("/productos/filtrar")
    public List<Producto> filtrar(
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) Double precioMin,
            @RequestParam(required = false) Double precioMax
    ) {
        return productoRepository.filtrar(categoria, marca, precioMin, precioMax);
    }

    @PostMapping("/productos")
    public Producto crear(@RequestBody Producto producto) {
        return productoRepository.save(producto);
    }

    @PutMapping("/productos/{id}")
    public Producto actualizar(@PathVariable Long id, @RequestBody Producto producto) {
        producto.setId(id);
        return productoRepository.save(producto);
    }

    @PatchMapping("/productos/{id}/deshabilitar")
    public Producto deshabilitar(@PathVariable Long id) {
        Producto p = productoRepository.findById(id).orElseThrow();
        p.setDisponible(false);
        return productoRepository.save(p);
    }

    @GetMapping("/productos/admin/todos")
    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    @PatchMapping("/productos/{id}/habilitar")
    public Producto habilitar(@PathVariable Long id) {
        Producto p = productoRepository.findById(id).orElseThrow();
        p.setDisponible(true);
        return productoRepository.save(p);
    }

    @GetMapping("/productos/comparar")
    public ResponseEntity<?> comparar(@RequestParam List<Long> ids) {

        if (ids.size() < 2 || ids.size() > 4) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Debes seleccionar entre 2 y 4 productos para comparar."));
        }

        List<Producto> productos = productoRepository.findAllById(ids)
                .stream()
                .filter(p -> Boolean.TRUE.equals(p.getDisponible()))
                .toList();

        if (productos.size() < 2) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No se encontraron suficientes productos disponibles con esos IDs."));
        }

        return ResponseEntity.ok(productos);
    }
}