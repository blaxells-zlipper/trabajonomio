package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.model.Resena;
import org.example.ecommercebackend.model.Usuario;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.example.ecommercebackend.repository.ResenaRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResenaControllerTest {

    @Mock
    private ResenaRepository resenaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ResenaController resenaController;

    private Producto producto;
    private Usuario usuario;
    private Resena resena;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop Lenovo");

        usuario = new Usuario();
        usuario.setNombre("Steven");
        usuario.setApellidos("Saldaña");
        usuario.setCorreo("steven@test.com");

        resena = new Resena();
        resena.setId(1L);
        resena.setProducto(producto);
        resena.setUsuario(usuario);
        resena.setTitulo("Buen producto");
        resena.setComentario("Funciona correctamente");
        resena.setCalificacion(5);
        resena.setFechaCreacion(LocalDateTime.now());
    }

    @Test
    void listarPorProducto_cuandoProductoExiste_debeRetornarResenasYPromedio() {
        Long productoId = 10L;

        when(productoRepository.existsById(productoId))
                .thenReturn(true);

        when(resenaRepository.findByProductoId(productoId))
                .thenReturn(List.of(resena));

        when(resenaRepository.promedioCalificacion(productoId))
                .thenReturn(5.0);

        ResponseEntity<?> response = resenaController.listarPorProducto(productoId);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("promedio"));
        assertTrue(response.getBody().toString().contains("totalResenas"));
        assertTrue(response.getBody().toString().contains("Buen producto"));

        verify(productoRepository).existsById(productoId);
        verify(resenaRepository).findByProductoId(productoId);
        verify(resenaRepository).promedioCalificacion(productoId);
    }

    @Test
    void listarPorProducto_cuandoProductoNoExiste_debeRetornarNotFound() {
        Long productoId = 99L;

        when(productoRepository.existsById(productoId))
                .thenReturn(false);

        ResponseEntity<?> response = resenaController.listarPorProducto(productoId);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Producto no encontrado"));

        verify(productoRepository).existsById(productoId);
        verify(resenaRepository, never()).findByProductoId(anyLong());
    }

    @Test
    void crear_cuandoDatosSonValidos_debeGuardarResena() {
        Long productoId = 10L;
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "calificacion", 5,
                "titulo", "Excelente",
                "comentario", "Muy buen producto"
        );

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(usuarioRepository.findById(usuarioId))
                .thenReturn(Optional.of(usuario));

        when(resenaRepository.findByProductoIdAndUsuarioId(productoId, usuarioId))
                .thenReturn(Optional.empty());

        when(resenaRepository.promedioCalificacion(productoId))
                .thenReturn(5.0);

        when(resenaRepository.findByProductoId(productoId))
                .thenReturn(List.of(resena));

        ResponseEntity<?> response = resenaController.crear(productoId, body);

        assertEquals(201, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Reseña publicada correctamente"));
        assertTrue(response.getBody().toString().contains("nuevoPromedio"));

        verify(resenaRepository).save(any(Resena.class));
    }

    @Test
    void crear_cuandoProductoNoExiste_debeRetornarNotFound() {
        Long productoId = 99L;

        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "calificacion", 5,
                "titulo", "Excelente",
                "comentario", "Muy buen producto"
        );

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = resenaController.crear(productoId, body);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Producto no encontrado"));

        verify(productoRepository).findById(productoId);
        verify(resenaRepository, never()).save(any(Resena.class));
    }

    @Test
    void crear_cuandoUsuarioNoExiste_debeRetornarNotFound() {
        Long productoId = 10L;
        Long usuarioId = 99L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "calificacion", 5,
                "titulo", "Excelente",
                "comentario", "Muy buen producto"
        );

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(usuarioRepository.findById(usuarioId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = resenaController.crear(productoId, body);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Usuario no encontrado"));

        verify(resenaRepository, never()).save(any(Resena.class));
    }

    @Test
    void crear_cuandoUsuarioYaReseno_debeRetornarConflict() {
        Long productoId = 10L;
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "calificacion", 5,
                "titulo", "Excelente",
                "comentario", "Muy buen producto"
        );

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(usuarioRepository.findById(usuarioId))
                .thenReturn(Optional.of(usuario));

        when(resenaRepository.findByProductoIdAndUsuarioId(productoId, usuarioId))
                .thenReturn(Optional.of(resena));

        ResponseEntity<?> response = resenaController.crear(productoId, body);

        assertEquals(409, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Ya dejaste una reseña"));

        verify(resenaRepository, never()).save(any(Resena.class));
    }

    @Test
    void crear_cuandoCalificacionEsInvalida_debeRetornarBadRequest() {
        Long productoId = 10L;
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "calificacion", 6,
                "titulo", "Excelente",
                "comentario", "Muy buen producto"
        );

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        when(usuarioRepository.findById(usuarioId))
                .thenReturn(Optional.of(usuario));

        when(resenaRepository.findByProductoIdAndUsuarioId(productoId, usuarioId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = resenaController.crear(productoId, body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("La calificación debe ser entre 1 y 5"));

        verify(resenaRepository, never()).save(any(Resena.class));
    }
}