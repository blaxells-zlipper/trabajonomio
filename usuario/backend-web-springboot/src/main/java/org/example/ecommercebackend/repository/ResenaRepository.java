package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResenaRepository extends JpaRepository<Resena, Long> {

    @Query("SELECT r FROM Resena r JOIN FETCH r.usuario WHERE r.producto.id = :productoId ORDER BY r.fechaCreacion DESC")
    List<Resena> findByProductoId(@Param("productoId") Long productoId);

    @Query("SELECT COALESCE(AVG(r.calificacion), 0.0) FROM Resena r WHERE r.producto.id = :productoId")
    Double promedioCalificacion(@Param("productoId") Long productoId);

    @Query("SELECT r FROM Resena r WHERE r.producto.id = :productoId AND r.usuario.id = :usuarioId")
    Optional<Resena> findByProductoIdAndUsuarioId(@Param("productoId") Long productoId,
                                                  @Param("usuarioId") Long usuarioId);
}