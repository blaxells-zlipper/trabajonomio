package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.ProductoVisita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductoVisitaRepository extends JpaRepository<ProductoVisita, Long> {

    /** Todas las visitas de un usuario, ordenadas por más reciente */
    @Query("""
        SELECT pv FROM ProductoVisita pv
        JOIN FETCH pv.producto
        WHERE pv.usuarioId = :usuarioId
        ORDER BY pv.fechaVisita DESC
    """)
    List<ProductoVisita> findByUsuarioIdOrderByFechaDesc(@Param("usuarioId") Long usuarioId);

    /**
     * Categorías más visitadas por un usuario (para alimentar recomendaciones).
     * Devuelve Object[] { categoria (String), conteo (Long) }
     */
    @Query("""
        SELECT pv.producto.categoria, COUNT(pv) AS conteo
        FROM ProductoVisita pv
        WHERE pv.usuarioId = :usuarioId
        GROUP BY pv.producto.categoria
        ORDER BY conteo DESC
    """)
    List<Object[]> categoriasMasVisitadasPorUsuario(@Param("usuarioId") Long usuarioId);
}