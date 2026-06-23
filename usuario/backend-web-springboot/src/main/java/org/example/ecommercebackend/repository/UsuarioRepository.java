package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Usuario findByCorreo(String correo);

    @Query("""
        SELECT u FROM Usuario u
        WHERE LOWER(u.nombre)   LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(u.correo)   LIKE LOWER(CONCAT('%', :q, '%'))
    """)
    List<Usuario> buscarPorNombreOCorreo(@Param("q") String q);
}