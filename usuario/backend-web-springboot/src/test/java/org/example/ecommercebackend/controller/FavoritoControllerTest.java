package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Favorito;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.FavoritoRepository;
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
class FavoritoControllerTest {

    @Mock
    private FavoritoRepository favoritoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private FavoritoController favoritoController;

    private Producto producto;
    private Favorito favorito;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop Lenovo");
        producto.setDisponible(true);

        favorito = new Favorito();
        favorito.setUsuarioId(1L);
        favorito.setProducto(producto);
    }

    @Test
    void obtener_debeRetornarFavoritosDelUsuario() {
        Long usuarioId = 1L;

        when(favoritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of(favorito));

        List<Favorito> resultado = favoritoController.obtener(usuarioId);

        assertEquals(1, resultado.size());
        assertEquals(usuarioId, resultado.get(0).getUsuarioId());
        assertEquals("Laptop Lenovo", resultado.get(0).getProducto().getNombre());

        verify(favoritoRepository).findByUsuarioId(usuarioId);
    }

    @Test
    void toggle_cuandoNoExisteFavorito_debeAgregarAFavoritos() {
        Long usuarioId = 1L;
        Long productoId = 10L;

        when(favoritoRepository.findByUsuarioIdAndProductoId(usuarioId, productoId))
                .thenReturn(Optional.empty());

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        ResponseEntity<?> response = favoritoController.toggle(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Agregado a favoritos"));
        assertTrue(response.getBody().toString().contains("true"));

        verify(favoritoRepository).findByUsuarioIdAndProductoId(usuarioId, productoId);
        verify(productoRepository).findById(productoId);
        verify(favoritoRepository).save(any(Favorito.class));
        verify(favoritoRepository, never()).deleteByUsuarioIdAndProductoId(anyLong(), anyLong());
    }

    @Test
    void toggle_cuandoYaExisteFavorito_debeEliminarDeFavoritos() {
        Long usuarioId = 1L;
        Long productoId = 10L;

        when(favoritoRepository.findByUsuarioIdAndProductoId(usuarioId, productoId))
                .thenReturn(Optional.of(favorito));

        ResponseEntity<?> response = favoritoController.toggle(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Eliminado de favoritos"));
        assertTrue(response.getBody().toString().contains("false"));

        verify(favoritoRepository).findByUsuarioIdAndProductoId(usuarioId, productoId);
        verify(favoritoRepository).deleteByUsuarioIdAndProductoId(usuarioId, productoId);
        verify(productoRepository, never()).findById(anyLong());
        verify(favoritoRepository, never()).save(any(Favorito.class));
    }

    @Test
    void toggle_cuandoProductoNoExiste_debeLanzarRuntimeException() {
        Long usuarioId = 1L;
        Long productoId = 99L;

        when(favoritoRepository.findByUsuarioIdAndProductoId(usuarioId, productoId))
                .thenReturn(Optional.empty());

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> favoritoController.toggle(Map.of("usuarioId", usuarioId, "productoId", productoId))
        );

        assertEquals("Producto no encontrado", exception.getMessage());

        verify(favoritoRepository).findByUsuarioIdAndProductoId(usuarioId, productoId);
        verify(productoRepository).findById(productoId);
        verify(favoritoRepository, never()).save(any(Favorito.class));
    }
}