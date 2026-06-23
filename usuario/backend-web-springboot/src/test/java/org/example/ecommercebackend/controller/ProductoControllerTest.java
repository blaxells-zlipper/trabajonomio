package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Producto;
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
class ProductoControllerTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoController productoController;

    private Producto producto1;
    private Producto producto2;

    @BeforeEach
    void setUp() {
        producto1 = new Producto();
        producto1.setId(1L);
        producto1.setNombre("Laptop Lenovo");
        producto1.setMarca("Lenovo");
        producto1.setCategoria("Laptop");
        producto1.setPrecio(2500.0);
        producto1.setDisponible(true);

        producto2 = new Producto();
        producto2.setId(2L);
        producto2.setNombre("Mouse Logitech");
        producto2.setMarca("Logitech");
        producto2.setCategoria("Mouse");
        producto2.setPrecio(120.0);
        producto2.setDisponible(true);
    }

    @Test
    void listar_debeRetornarProductosDisponibles() {
        when(productoRepository.findByDisponibleTrue())
                .thenReturn(List.of(producto1, producto2));

        List<Producto> resultado = productoController.listar();

        assertEquals(2, resultado.size());
        assertEquals("Laptop Lenovo", resultado.get(0).getNombre());

        verify(productoRepository).findByDisponibleTrue();
    }

    @Test
    void filtrar_debeRetornarProductosFiltrados() {
        when(productoRepository.filtrar("Laptop", "Lenovo", 1000.0, 3000.0))
                .thenReturn(List.of(producto1));

        List<Producto> resultado = productoController.filtrar(
                "Laptop",
                "Lenovo",
                1000.0,
                3000.0
        );

        assertEquals(1, resultado.size());
        assertEquals("Lenovo", resultado.get(0).getMarca());

        verify(productoRepository).filtrar("Laptop", "Lenovo", 1000.0, 3000.0);
    }

    @Test
    void crear_debeGuardarProducto() {
        when(productoRepository.save(producto1))
                .thenReturn(producto1);

        Producto resultado = productoController.crear(producto1);

        assertEquals("Laptop Lenovo", resultado.getNombre());
        assertEquals(2500.0, resultado.getPrecio());

        verify(productoRepository).save(producto1);
    }

    @Test
    void actualizar_debeAsignarIdYGuardarProducto() {
        when(productoRepository.save(producto1))
                .thenReturn(producto1);

        Producto resultado = productoController.actualizar(1L, producto1);

        assertEquals(1L, resultado.getId());
        verify(productoRepository).save(producto1);
    }

    @Test
    void deshabilitar_debeCambiarDisponibleAFalse() {
        when(productoRepository.findById(1L))
                .thenReturn(Optional.of(producto1));

        when(productoRepository.save(producto1))
                .thenReturn(producto1);

        Producto resultado = productoController.deshabilitar(1L);

        assertFalse(resultado.getDisponible());

        verify(productoRepository).findById(1L);
        verify(productoRepository).save(producto1);
    }

    @Test
    void habilitar_debeCambiarDisponibleATrue() {
        producto1.setDisponible(false);

        when(productoRepository.findById(1L))
                .thenReturn(Optional.of(producto1));

        when(productoRepository.save(producto1))
                .thenReturn(producto1);

        Producto resultado = productoController.habilitar(1L);

        assertTrue(resultado.getDisponible());

        verify(productoRepository).findById(1L);
        verify(productoRepository).save(producto1);
    }

    @Test
    void comparar_cuandoIdsSonMenosDeDos_debeRetornarBadRequest() {
        ResponseEntity<?> response = productoController.comparar(List.of(1L));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Debes seleccionar entre 2 y 4 productos"));

        verify(productoRepository, never()).findAllById(any());
    }

    @Test
    void comparar_cuandoProductosDisponiblesSonSuficientes_debeRetornarOk() {
        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        ResponseEntity<?> response = productoController.comparar(List.of(1L, 2L));

        assertEquals(200, response.getStatusCode().value());

        List<?> productos = (List<?>) response.getBody();
        assertEquals(2, productos.size());

        verify(productoRepository).findAllById(List.of(1L, 2L));
    }

    @Test
    void comparar_cuandoNoHaySuficientesDisponibles_debeRetornarBadRequest() {
        producto2.setDisponible(false);

        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        ResponseEntity<?> response = productoController.comparar(List.of(1L, 2L));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("No se encontraron suficientes productos"));

        verify(productoRepository).findAllById(List.of(1L, 2L));
    }
}