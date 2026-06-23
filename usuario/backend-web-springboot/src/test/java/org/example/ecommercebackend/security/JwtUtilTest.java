package org.example.ecommercebackend.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil();

    @Test
    void generarToken_debeCrearTokenNoNulo() {
        String token = jwtUtil.generarToken("steven@test.com");

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void extraerCorreo_debeRetornarCorreoDelToken() {
        String correo = "steven@test.com";
        String token = jwtUtil.generarToken(correo);

        String correoExtraido = jwtUtil.extraerCorreo(token);

        assertEquals(correo, correoExtraido);
    }

    @Test
    void validarToken_cuandoTokenEsValido_debeRetornarTrue() {
        String token = jwtUtil.generarToken("steven@test.com");

        boolean valido = jwtUtil.validarToken(token);

        assertTrue(valido);
    }

    @Test
    void validarToken_cuandoTokenEsInvalido_debeRetornarFalse() {
        boolean valido = jwtUtil.validarToken("token-invalido");

        assertFalse(valido);
    }
}