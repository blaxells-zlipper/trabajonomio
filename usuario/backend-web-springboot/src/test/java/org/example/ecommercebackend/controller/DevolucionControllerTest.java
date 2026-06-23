package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Devolucion;
import org.example.ecommercebackend.model.Pedido;
import org.example.ecommercebackend.model.Usuario;
import org.example.ecommercebackend.repository.DevolucionRepository;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.example.ecommercebackend.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DevolucionControllerTest {

    @Mock
    private DevolucionRepository devolucionRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private DevolucionController devolucionController;

    private Pedido pedido;
    private Usuario usuario;
    private Devolucion devolucion;

    @BeforeEach
    void setUp() {
        pedido = new Pedido();
        pedido.setUsuarioId(1L);
        pedido.setEstado("ENTREGADO");
        pedido.setNumeroOrden("TN-ABC123");
        pedido.setFechaEntrega(LocalDateTime.now().minusDays(2));
        pedido.setMetodoPago("TARJETA");
        pedido.setTotal(2500.0);

        usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);
        usuario.setNombre("Steven");
        usuario.setApellidos("Saldaña");
        usuario.setCorreo("steven@test.com");
        usuario.setDni("12345678");

        devolucion = new Devolucion();
        ReflectionTestUtils.setField(devolucion, "id", 1L);
        devolucion.setPedidoId(10L);
        devolucion.setUsuarioId(1L);
        devolucion.setNumeroOrden("TN-ABC123");
        devolucion.setMotivo("PRODUCTO_DEFECTUOSO");
        devolucion.setDescripcion("Producto llegó defectuoso");
        devolucion.setEstado("PENDIENTE");
        devolucion.setFechaSolicitud(LocalDateTime.now());
        devolucion.setDatosBancariosEnviados(false);
    }

    @Test
    void solicitarDevolucion_cuandoDatosSonValidos_debeCrearSolicitud() {
        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "pedidoId", 10L,
                "motivo", "PRODUCTO_DEFECTUOSO",
                "descripcion", "Producto llegó defectuoso"
        );

        when(pedidoRepository.findById(10L))
                .thenReturn(Optional.of(pedido));

        when(devolucionRepository.findByPedidoId(10L))
                .thenReturn(Optional.empty());

        when(devolucionRepository.save(any(Devolucion.class)))
                .thenReturn(devolucion);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = devolucionController.solicitarDevolucion(body);

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("solicitud de devolución"));
        assertTrue(response.getBody().toString().contains("PENDIENTE"));

        verify(devolucionRepository).save(any(Devolucion.class));
        verify(emailService).enviarConfirmacionDevolucion("steven@test.com", "TN-ABC123");
    }

    @Test
    void solicitarDevolucion_cuandoFaltanCampos_debeRetornarBadRequest() {
        ResponseEntity<?> response = devolucionController.solicitarDevolucion(
                Map.of("usuarioId", 1L)
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Faltan campos obligatorios"));

        verify(pedidoRepository, never()).findById(anyLong());
        verify(devolucionRepository, never()).save(any(Devolucion.class));
    }

    @Test
    void solicitarDevolucion_cuandoMotivoEsInvalido_debeRetornarBadRequest() {
        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "pedidoId", 10L,
                "motivo", "MOTIVO_RARO"
        );

        ResponseEntity<?> response = devolucionController.solicitarDevolucion(body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Motivo inválido"));

        verify(pedidoRepository, never()).findById(anyLong());
    }

    @Test
    void solicitarDevolucion_cuandoPedidoNoExiste_debeRetornarNotFound() {
        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "pedidoId", 99L,
                "motivo", "PRODUCTO_DEFECTUOSO"
        );

        when(pedidoRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = devolucionController.solicitarDevolucion(body);

        assertEquals(404, response.getStatusCode().value());

        verify(devolucionRepository, never()).save(any(Devolucion.class));
    }

    @Test
    void solicitarDevolucion_cuandoPedidoNoPerteneceAlUsuario_debeRetornarForbidden() {
        pedido.setUsuarioId(2L);

        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "pedidoId", 10L,
                "motivo", "PRODUCTO_DEFECTUOSO"
        );

        when(pedidoRepository.findById(10L))
                .thenReturn(Optional.of(pedido));

        ResponseEntity<?> response = devolucionController.solicitarDevolucion(body);

        assertEquals(403, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("no pertenece al usuario"));

        verify(devolucionRepository, never()).save(any(Devolucion.class));
    }

    @Test
    void solicitarDevolucion_cuandoPedidoNoEstaEntregado_debeRetornarBadRequest() {
        pedido.setEstado("PENDIENTE");

        Map<String, Object> body = Map.of(
                "usuarioId", 1L,
                "pedidoId", 10L,
                "motivo", "PRODUCTO_DEFECTUOSO"
        );

        when(pedidoRepository.findById(10L))
                .thenReturn(Optional.of(pedido));

        ResponseEntity<?> response = devolucionController.solicitarDevolucion(body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Solo se pueden devolver pedidos"));

        verify(devolucionRepository, never()).save(any(Devolucion.class));
    }

    @Test
    void guardarDatosBancarios_cuandoDatosSonValidos_debeGuardarDatos() {
        devolucion.setEstado("APROBADA");
        devolucion.setDatosBancariosEnviados(false);

        when(devolucionRepository.findById(1L))
                .thenReturn(Optional.of(devolucion));

        when(pedidoRepository.findById(10L))
                .thenReturn(Optional.of(pedido));

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = devolucionController.guardarDatosBancarios(
                1L,
                Map.of(
                        "banco", "BCP",
                        "tipoCuenta", "AHORROS",
                        "numeroCci", "12345678901234567890"
                )
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals("BCP", devolucion.getBanco());
        assertEquals("AHORROS", devolucion.getTipoCuenta());
        assertEquals("12345678901234567890", devolucion.getNumeroCci());
        assertTrue(devolucion.getDatosBancariosEnviados());

        verify(devolucionRepository).save(devolucion);
        verify(emailService).enviarResolucionDevolucion(
                eq("steven@test.com"),
                eq("TN-ABC123"),
                eq("DATOS_BANCARIOS_RECIBIDOS"),
                anyString()
        );
    }

    @Test
    void resolverDevolucion_cuandoEstadoEsValido_debeResolverSolicitud() {
        when(devolucionRepository.findById(1L))
                .thenReturn(Optional.of(devolucion));

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        ResponseEntity<?> response = devolucionController.resolverDevolucion(
                1L,
                Map.of(
                        "estado", "APROBADA",
                        "comentarioAdmin", "Procede devolución",
                        "tipoResolucion", "REEMBOLSO"
                )
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals("APROBADA", devolucion.getEstado());
        assertEquals("Procede devolución", devolucion.getComentarioAdmin());
        assertEquals("REEMBOLSO", devolucion.getTipoResolucion());
        assertNotNull(devolucion.getFechaResolucion());

        verify(devolucionRepository).save(devolucion);
        verify(emailService).enviarResolucionDevolucion(
                "steven@test.com",
                "TN-ABC123",
                "APROBADA",
                "Procede devolución"
        );
    }

    @Test
    void listarTodas_conEstado_debeRetornarDevolucionesFiltradas() {
        when(devolucionRepository.findByEstadoOrderByFechaSolicitudAsc("PENDIENTE"))
                .thenReturn(List.of(devolucion));

        ResponseEntity<?> response = devolucionController.listarTodas("pendiente");

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("TN-ABC123"));

        verify(devolucionRepository).findByEstadoOrderByFechaSolicitudAsc("PENDIENTE");
    }
}