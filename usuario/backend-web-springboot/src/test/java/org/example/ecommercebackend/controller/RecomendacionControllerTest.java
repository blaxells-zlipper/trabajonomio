package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.ConfigRecomendacion;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.model.ProductoVisita;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.example.ecommercebackend.repository.ProductoVisitaRepository;
import org.example.ecommercebackend.service.RecomendacionService;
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
class RecomendacionControllerTest {

    @Mock
    private RecomendacionService recomendacionService;

    @Mock
    private ProductoVisitaRepository visitaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private RecomendacionController recomendacionController;

    private Producto producto;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop Lenovo");
        producto.setCategoria("Laptop");
        producto.setDisponible(true);
    }

    @Test
    void obtenerRecomendaciones_debeRetornarProductosRecomendados() {
        Long usuarioId = 1L;

        when(recomendacionService.recomendar(usuarioId))
                .thenReturn(List.of(producto));

        ResponseEntity<List<Producto>> response =
                recomendacionController.obtenerRecomendaciones(usuarioId);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals("Laptop Lenovo", response.getBody().get(0).getNombre());

        verify(recomendacionService).recomendar(usuarioId);
    }

    @Test
    void registrarVisita_cuandoDatosSonValidos_debeGuardarVisita() {
        Long usuarioId = 1L;
        Long productoId = 10L;

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.of(producto));

        ResponseEntity<?> response = recomendacionController.registrarVisita(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Visita registrada"));

        verify(productoRepository).findById(productoId);
        verify(visitaRepository).save(any(ProductoVisita.class));
    }

    @Test
    void registrarVisita_cuandoFaltaUsuarioId_debeRetornarBadRequest() {
        ResponseEntity<?> response = recomendacionController.registrarVisita(
                Map.of("productoId", 10L)
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("usuarioId y productoId son requeridos"));

        verify(productoRepository, never()).findById(anyLong());
        verify(visitaRepository, never()).save(any(ProductoVisita.class));
    }

    @Test
    void registrarVisita_cuandoProductoNoExiste_debeRetornarNotFound() {
        Long usuarioId = 1L;
        Long productoId = 99L;

        when(productoRepository.findById(productoId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = recomendacionController.registrarVisita(
                Map.of("usuarioId", usuarioId, "productoId", productoId)
        );

        assertEquals(404, response.getStatusCode().value());

        verify(productoRepository).findById(productoId);
        verify(visitaRepository, never()).save(any(ProductoVisita.class));
    }

    @Test
    void obtenerConfig_debeRetornarConfiguracionActual() {
        ConfigRecomendacion config = new ConfigRecomendacion();
        config.setCantidadResultados(8);
        config.setPesoPedidos(40);
        config.setPesoFavoritos(30);
        config.setPesoVisitas(20);
        config.setPesoResenas(10);

        when(recomendacionService.obtenerConfig())
                .thenReturn(config);

        ResponseEntity<ConfigRecomendacion> response = recomendacionController.obtenerConfig();

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(8, response.getBody().getCantidadResultados());
        assertEquals(40, response.getBody().getPesoPedidos());

        verify(recomendacionService).obtenerConfig();
    }

    @Test
    void actualizarConfig_cuandoConfigEsValida_debeGuardarConfig() {
        ConfigRecomendacion config = new ConfigRecomendacion();
        config.setPesoPedidos(40);
        config.setPesoFavoritos(30);
        config.setPesoVisitas(20);
        config.setPesoResenas(10);
        config.setCantidadResultados(8);

        when(recomendacionService.guardarConfig(config))
                .thenReturn(config);

        ResponseEntity<?> response = recomendacionController.actualizarConfig(config);

        assertEquals(200, response.getStatusCode().value());
        assertSame(config, response.getBody());

        verify(recomendacionService).guardarConfig(config);
    }

    @Test
    void actualizarConfig_cuandoSumaPesosEsCero_debeRetornarBadRequest() {
        ConfigRecomendacion config = new ConfigRecomendacion();
        config.setPesoPedidos(0);
        config.setPesoFavoritos(0);
        config.setPesoVisitas(0);
        config.setPesoResenas(0);
        config.setCantidadResultados(8);

        ResponseEntity<?> response = recomendacionController.actualizarConfig(config);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("La suma de pesos no puede ser 0"));

        verify(recomendacionService, never()).guardarConfig(any(ConfigRecomendacion.class));
    }

    @Test
    void actualizarConfig_cuandoCantidadResultadosEsMenorACinco_debeRetornarBadRequest() {
        ConfigRecomendacion config = new ConfigRecomendacion();
        config.setPesoPedidos(40);
        config.setPesoFavoritos(30);
        config.setPesoVisitas(20);
        config.setPesoResenas(10);
        config.setCantidadResultados(4);

        ResponseEntity<?> response = recomendacionController.actualizarConfig(config);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("La cantidad de resultados debe ser al menos 5"));

        verify(recomendacionService, never()).guardarConfig(any(ConfigRecomendacion.class));
    }
}