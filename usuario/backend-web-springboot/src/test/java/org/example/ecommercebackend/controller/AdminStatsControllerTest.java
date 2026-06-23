package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Pedido;
import org.example.ecommercebackend.model.PedidoItem;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminStatsControllerTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private AdminStatsController adminStatsController;

    private Pedido pedidoActual;
    private Pedido pedidoAnterior;
    private Producto producto;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Laptop Lenovo");

        PedidoItem item = new PedidoItem();
        item.setProducto(producto);
        item.setCantidad(2);
        item.setPrecioUnitario(2500.0);

        pedidoActual = new Pedido();
        pedidoActual.setUsuarioId(1L);
        pedidoActual.setEstado("ENTREGADO");
        pedidoActual.setTotal(5000.0);
        pedidoActual.setFecha(LocalDateTime.of(2026, 6, 15, 10, 0));
        pedidoActual.setItems(List.of(item));

        pedidoAnterior = new Pedido();
        pedidoAnterior.setUsuarioId(2L);
        pedidoAnterior.setEstado("ENTREGADO");
        pedidoAnterior.setTotal(3000.0);
        pedidoAnterior.setFecha(LocalDateTime.of(2026, 5, 15, 10, 0));
    }

    @Test
    void getEstadisticasVentas_conRangoDebeRetornarTotalCantidadYTopProductos() {
        when(pedidoRepository.findAll())
                .thenReturn(List.of(pedidoActual, pedidoAnterior));

        Map<String, Object> resultado = adminStatsController.getEstadisticasVentas(
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 30)
        );

        assertEquals(5000.0, resultado.get("totalPeriodoActual"));
        assertEquals(1, resultado.get("cantidadPedidos"));
        assertTrue(resultado.containsKey("topProductosMasVendidos"));
        assertTrue(resultado.containsKey("desde"));
        assertTrue(resultado.containsKey("hasta"));

        List<?> topProductos = (List<?>) resultado.get("topProductosMasVendidos");
        assertEquals(1, topProductos.size());

        Map<?, ?> productoTop = (Map<?, ?>) topProductos.get(0);
        assertEquals(1L, productoTop.get("productoId"));
        assertEquals("Laptop Lenovo", productoTop.get("nombre"));
        assertEquals(2L, productoTop.get("cantidadVendida"));

        verify(pedidoRepository).findAll();
    }

    @Test
    void getEstadisticasVentas_sinPedidosDebeRetornarCeros() {
        when(pedidoRepository.findAll())
                .thenReturn(List.of());

        Map<String, Object> resultado = adminStatsController.getEstadisticasVentas(
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 30)
        );

        assertEquals(0.0, resultado.get("totalPeriodoActual"));
        assertEquals(0.0, resultado.get("totalPeriodoAnterior"));
        assertEquals(0, resultado.get("cantidadPedidos"));

        List<?> topProductos = (List<?>) resultado.get("topProductosMasVendidos");
        assertTrue(topProductos.isEmpty());

        verify(pedidoRepository).findAll();
    }

    @Test
    void getEstadisticasVentas_cuandoPedidoNoTieneItemsDebeRetornarTopVacio() {
        pedidoActual.setItems(null);

        when(pedidoRepository.findAll())
                .thenReturn(List.of(pedidoActual));

        Map<String, Object> resultado = adminStatsController.getEstadisticasVentas(
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 30)
        );

        assertEquals(5000.0, resultado.get("totalPeriodoActual"));
        assertEquals(1, resultado.get("cantidadPedidos"));

        List<?> topProductos = (List<?>) resultado.get("topProductosMasVendidos");
        assertTrue(topProductos.isEmpty());

        verify(pedidoRepository).findAll();
    }
}