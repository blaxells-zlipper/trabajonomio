package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.*;
import org.example.ecommercebackend.repository.*;
import org.example.ecommercebackend.service.EmailService;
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
class PedidoControllerTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private CuponRepository cuponRepository;

    @InjectMocks
    private PedidoController pedidoController;

    private Producto producto;
    private CarritoItem carritoItem;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop Lenovo");
        producto.setPrecio(2500.0);
        producto.setStock(5);

        carritoItem = new CarritoItem();
        carritoItem.setUsuarioId(1L);
        carritoItem.setProducto(producto);
        carritoItem.setCantidad(2);
    }

    @Test
    void obtenerPorUsuario_debeRetornarPedidosDelUsuario() {
        Long usuarioId = 1L;

        Pedido pedido = new Pedido();
        pedido.setUsuarioId(usuarioId);
        pedido.setEstado("PENDIENTE");
        pedido.setTotal(5000.0);

        when(pedidoRepository.findPedidosCompletosByUsuarioId(usuarioId))
                .thenReturn(List.of(pedido));

        List<Pedido> resultado = pedidoController.obtenerPorUsuario(usuarioId);

        assertEquals(1, resultado.size());
        assertEquals(usuarioId, resultado.get(0).getUsuarioId());
        assertEquals("PENDIENTE", resultado.get(0).getEstado());

        verify(pedidoRepository).findPedidosCompletosByUsuarioId(usuarioId);
    }

    @Test
    void checkout_cuandoCarritoEstaVacio_debeRetornarBadRequest() {
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "direccionEnvio", "Av. Siempre Viva 123",
                "metodoPago", "TARJETA"
        );

        when(carritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of());

        ResponseEntity<?> response = pedidoController.checkout(body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("El carrito está vacío"));

        verify(carritoRepository).findByUsuarioId(usuarioId);
        verify(pedidoRepository, never()).save(any(Pedido.class));
        verify(carritoRepository, never()).deleteByUsuarioId(anyLong());
    }

    @Test
    void checkout_sinCupon_debeCrearPedidoYVaciarCarrito() {
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "direccionEnvio", "Av. Siempre Viva 123",
                "metodoPago", "TARJETA"
        );

        when(carritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of(carritoItem));

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> response = pedidoController.checkout(body);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Pedido creado exitosamente"));
        assertTrue(response.getBody().toString().contains("5000.0"));

        verify(carritoRepository).findByUsuarioId(usuarioId);
        verify(pedidoRepository, times(2)).save(any(Pedido.class));
        verify(carritoRepository).deleteByUsuarioId(usuarioId);
        verify(cuponRepository, never()).findByCodigo(anyString());
    }

    @Test
    void checkout_conCuponValido_debeAplicarDescuento() {
        Long usuarioId = 1L;

        Cupon cupon = new Cupon();
        cupon.setCodigo("TECH10");
        cupon.setPorcentaje(10);
        cupon.setActivo(true);
        cupon.setFechaInicio(LocalDateTime.now().minusDays(1));
        cupon.setFechaExpiracion(LocalDateTime.now().plusDays(5));
        cupon.setVecesUsado(0);
        cupon.setLimiteUsos(10);
        cupon.setFechaCreacion(LocalDateTime.now());

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "direccionEnvio", "Av. Siempre Viva 123",
                "metodoPago", "TARJETA",
                "codigoCupon", "tech10"
        );

        when(carritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of(carritoItem));

        when(cuponRepository.findByCodigo("TECH10"))
                .thenReturn(Optional.of(cupon));

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> response = pedidoController.checkout(body);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Pedido creado exitosamente"));
        assertTrue(response.getBody().toString().contains("TECH10"));
        assertTrue(response.getBody().toString().contains("500.0"));
        assertTrue(response.getBody().toString().contains("4500.0"));
        assertEquals(1, cupon.getVecesUsado());

        verify(cuponRepository).findByCodigo("TECH10");
        verify(cuponRepository).save(cupon);
        verify(pedidoRepository, times(2)).save(any(Pedido.class));
        verify(carritoRepository).deleteByUsuarioId(usuarioId);
    }

    @Test
    void checkout_conCuponInexistente_debeRetornarBadRequest() {
        Long usuarioId = 1L;

        Map<String, Object> body = Map.of(
                "usuarioId", usuarioId,
                "direccionEnvio", "Av. Siempre Viva 123",
                "metodoPago", "TARJETA",
                "codigoCupon", "NOEXISTE"
        );

        when(carritoRepository.findByUsuarioId(usuarioId))
                .thenReturn(List.of(carritoItem));

        when(cuponRepository.findByCodigo("NOEXISTE"))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = pedidoController.checkout(body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("El cupón ingresado no existe"));

        verify(cuponRepository).findByCodigo("NOEXISTE");
        verify(pedidoRepository, never()).save(any(Pedido.class));
        verify(carritoRepository, never()).deleteByUsuarioId(anyLong());
    }

    @Test
    void actualizarEstado_cuandoPedidoExiste_debeActualizarEstadoYEnviarCorreo() {
        Long pedidoId = 1L;

        Pedido pedido = new Pedido();
        pedido.setUsuarioId(2L);
        pedido.setNumeroOrden("TN-ABC123");
        pedido.setEstado("PENDIENTE");

        Usuario usuario = new Usuario();
        usuario.setCorreo("cliente@test.com");

        when(pedidoRepository.findById(pedidoId))
                .thenReturn(Optional.of(pedido));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = pedidoController.actualizarEstado(
                pedidoId,
                Map.of("estado", "ENTREGADO")
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals("ENTREGADO", pedido.getEstado());
        assertNotNull(pedido.getFechaEntrega());
        assertTrue(response.getBody().toString().contains("Estado actualizado correctamente"));

        verify(pedidoRepository).save(pedido);
        verify(emailService).enviarCambioEstadoPedido(
                "cliente@test.com",
                "TN-ABC123",
                "ENTREGADO"
        );
    }

    @Test
    void actualizarEstado_cuandoPedidoNoExiste_debeRetornarNotFound() {
        Long pedidoId = 99L;

        when(pedidoRepository.findById(pedidoId))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = pedidoController.actualizarEstado(
                pedidoId,
                Map.of("estado", "ENTREGADO")
        );

        assertEquals(404, response.getStatusCode().value());

        verify(pedidoRepository).findById(pedidoId);
        verify(pedidoRepository, never()).save(any(Pedido.class));
        verify(emailService, never()).enviarCambioEstadoPedido(anyString(), anyString(), anyString());
    }
}