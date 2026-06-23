package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @Query("""
        SELECT DISTINCT p
        FROM Pedido p
        LEFT JOIN FETCH p.items pi
        LEFT JOIN FETCH pi.producto
        WHERE p.usuarioId = :usuarioId
        ORDER BY p.fecha DESC
    """)
    List<Pedido> findPedidosCompletosByUsuarioId(
            @Param("usuarioId") Long usuarioId
    );
    List<Pedido> findByEstado(String estado);

}