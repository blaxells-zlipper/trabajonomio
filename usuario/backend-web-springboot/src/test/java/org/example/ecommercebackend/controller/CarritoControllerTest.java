package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.CarritoItem;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.CarritoRepository;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarritoControllerTest {

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CarritoController carritoController;

    private Producto producto;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop Lenovo");
        producto.setPrecio(2500.0);
    }

    @Test
    void obtener_debeRetornarCarritoDelUsuario() {
        Long usuarioId = 1L;

        CarritoItem item = new CarritoItem();
        item.setUsuarioId(usuarioId);
        item.setProducto(producto);
        item.setCantidad(2);

        when(carritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of(item));

        List<CarritoItem> resultado = carritoController.obtener(usuarioId);

        assertEquals(1, resultado.size());
        assertEquals(usuarioId, resultado.get(0).getUsuarioId());
        assertEquals(2, resultado.get(0).getCantidad());

        verify(carritoRepository).findByUsuarioId(usuarioId);
    }

    @Test
    void agregar_cuandoProductoNoExisteEnCarrito_debeAgregarNuevoItem() {
        Long usuarioId = 1L;
        Long productoId = 10L;

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(carritoRepository.findByUsuarioIdAndProductoId(usuarioId, productoId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = carritoController.agregar(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Producto agregado al carrito"));

        verify(productoRepository).findById(productoId);
        verify(carritoRepository).findByUsuarioIdAndProductoId(usuarioId, productoId);
        verify(carritoRepository).save(any(CarritoItem.class));
    }

    @Test
    void agregar_cuandoProductoYaExiste_debeAumentarCantidad() {
        Long usuarioId = 1L;
        Long productoId = 10L;

        CarritoItem existente = new CarritoItem();
        existente.setUsuarioId(usuarioId);
        existente.setProducto(producto);
        existente.setCantidad(1);

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(carritoRepository.findByUsuarioIdAndProductoId(usuarioId, productoId))
                .thenReturn(Optional.of(existente));

        ResponseEntity<?> response = carritoController.agregar(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals(2, existente.getCantidad());
        assertTrue(response.getBody().toString().contains("Cantidad actualizada"));

        verify(carritoRepository).save(existente);
    }

    @Test
    void actualizar_cuandoCantidadEsMayorACero_debeActualizarCantidad() {
        Long itemId = 5L;

        CarritoItem item = new CarritoItem();
        item.setUsuarioId(1L);
        item.setProducto(producto);
        item.setCantidad(1);

        when(carritoRepository.findById(itemId))
                .thenReturn(Optional.of(item));

        ResponseEntity<?> response = carritoController.actualizar(
                itemId,
                Map.of("cantidad", 3)
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals(3, item.getCantidad());
        assertTrue(response.getBody().toString().contains("Cantidad actualizada"));

        verify(carritoRepository).save(item);
        verify(carritoRepository, never()).delete(any());
    }

    @Test
    void actualizar_cuandoCantidadEsCero_debeEliminarItem() {
        Long itemId = 5L;

        CarritoItem item = new CarritoItem();
        item.setUsuarioId(1L);
        item.setProducto(producto);
        item.setCantidad(1);

        when(carritoRepository.findById(itemId))
                .thenReturn(Optional.of(item));

        ResponseEntity<?> response = carritoController.actualizar(
                itemId,
                Map.of("cantidad", 0)
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Producto eliminado del carrito"));

        verify(carritoRepository).delete(item);
        verify(carritoRepository, never()).save(any());
    }

    @Test
    void eliminar_debeEliminarItemPorId() {
        Long itemId = 5L;

        ResponseEntity<?> response = carritoController.eliminar(itemId);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Producto eliminado del carrito"));

        verify(carritoRepository).deleteById(itemId);
    }
}