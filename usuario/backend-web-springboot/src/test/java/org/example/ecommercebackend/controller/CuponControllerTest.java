package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Cupon;
import org.example.ecommercebackend.repository.CuponRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuponControllerTest {

    @Mock
    private CuponRepository cuponRepository;

    @InjectMocks
    private CuponController cuponController;

    private Cupon cuponValido;

    @BeforeEach
    void setUp() {
        cuponValido = new Cupon();
        cuponValido.setCodigo("TECH10");
        cuponValido.setPorcentaje(10);
        cuponValido.setDescripcion("Descuento de prueba");
        cuponValido.setActivo(true);
        cuponValido.setFechaInicio(LocalDateTime.now().minusDays(1));
        cuponValido.setFechaExpiracion(LocalDateTime.now().plusDays(5));
        cuponValido.setVecesUsado(0);
        cuponValido.setLimiteUsos(10);
        cuponValido.setFechaCreacion(LocalDateTime.now());
    }

    @Test
    void validarCupon_cuandoCodigoEsValido_debeRetornarOk() {
        when(cuponRepository.findByCodigo("TECH10"))
                .thenReturn(Optional.of(cuponValido));

        ResponseEntity<?> response = cuponController.validarCupon(
                Map.of("codigo", "tech10")
        );

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("TECH10"));
        assertTrue(response.getBody().toString().contains("10"));

        verify(cuponRepository).findByCodigo("TECH10");
    }

    @Test
    void validarCupon_cuandoCodigoEstaVacio_debeRetornarBadRequest() {
        ResponseEntity<?> response = cuponController.validarCupon(
                Map.of("codigo", "   ")
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("El código del cupón es requerido"));

        verify(cuponRepository, never()).findByCodigo(anyString());
    }

    @Test
    void validarCupon_cuandoNoExiste_debeRetornarBadRequest() {
        when(cuponRepository.findByCodigo("NOEXISTE"))
                .thenReturn(Optional.empty());

        ResponseEntity<?> response = cuponController.validarCupon(
                Map.of("codigo", "NOEXISTE")
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("El cupón ingresado no existe"));

        verify(cuponRepository).findByCodigo("NOEXISTE");
    }

    @Test
    void validarCupon_cuandoEstaVencido_debeRetornarBadRequest() {
        cuponValido.setFechaInicio(LocalDateTime.now().minusDays(10));
        cuponValido.setFechaExpiracion(LocalDateTime.now().minusDays(1));

        when(cuponRepository.findByCodigo("TECH10"))
                .thenReturn(Optional.of(cuponValido));

        ResponseEntity<?> response = cuponController.validarCupon(
                Map.of("codigo", "TECH10")
        );

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Este cupón ha vencido"));

        verify(cuponRepository).findByCodigo("TECH10");
    }

    @Test
    void crear_cuandoDatosSonValidos_debeGuardarCupon() {
        Map<String, Object> body = Map.of(
                "codigo", "nuevo20",
                "porcentaje", 20,
                "descripcion", "Cupón nuevo",
                "fechaInicio", LocalDateTime.now().plusDays(1).toString(),
                "fechaExpiracion", LocalDateTime.now().plusDays(10).toString(),
                "limiteUsos", 50
        );

        when(cuponRepository.findByCodigo("NUEVO20"))
                .thenReturn(Optional.empty());

        when(cuponRepository.save(any(Cupon.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> response = cuponController.crear(body);

        assertEquals(200, response.getStatusCode().value());
        assertInstanceOf(Cupon.class, response.getBody());

        Cupon guardado = (Cupon) response.getBody();

        assertEquals("NUEVO20", guardado.getCodigo());
        assertEquals(20, guardado.getPorcentaje());
        assertEquals("Cupón nuevo", guardado.getDescripcion());
        assertTrue(guardado.getActivo());
        assertEquals(0, guardado.getVecesUsado());
        assertEquals(50, guardado.getLimiteUsos());

        verify(cuponRepository).findByCodigo("NUEVO20");
        verify(cuponRepository).save(any(Cupon.class));
    }

    @Test
    void crear_cuandoCodigoYaExiste_debeRetornarBadRequest() {
        Map<String, Object> body = Map.of(
                "codigo", "TECH10",
                "porcentaje", 10,
                "fechaInicio", LocalDateTime.now().plusDays(1).toString(),
                "fechaExpiracion", LocalDateTime.now().plusDays(10).toString()
        );

        when(cuponRepository.findByCodigo("TECH10"))
                .thenReturn(Optional.of(cuponValido));

        ResponseEntity<?> response = cuponController.crear(body);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("Ya existe un cupón con el código"));

        verify(cuponRepository).findByCodigo("TECH10");
        verify(cuponRepository, never()).save(any(Cupon.class));
    }
}