package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusquedaControllerTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private BusquedaController busquedaController;

    private Producto producto;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Laptop Lenovo");
        producto.setMarca("Lenovo");
        producto.setCategoria("Laptop");
        producto.setPrecio(2500.0);
        producto.setDisponible(true);
    }

    @Test
    void buscar_debeRetornarProductosEncontrados() {
        String query = "laptop";

        when(productoRepository.buscar(query))
                .thenReturn(List.of(producto));

        List<Producto> resultado = busquedaController.buscar(query);

        assertEquals(1, resultado.size());
        assertEquals("Laptop Lenovo", resultado.get(0).getNombre());
        assertEquals("Lenovo", resultado.get(0).getMarca());

        verify(productoRepository).buscar(query);
    }

    @Test
    void buscar_cuandoNoHayResultados_debeRetornarListaVacia() {
        String query = "producto-inexistente";

        when(productoRepository.buscar(query))
                .thenReturn(List.of());

        List<Producto> resultado = busquedaController.buscar(query);

        assertTrue(resultado.isEmpty());

        verify(productoRepository).buscar(query);
    }
}