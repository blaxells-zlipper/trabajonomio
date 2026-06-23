package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.Devolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    List<Devolucion> findByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);

    Optional<Devolucion> findByPedidoId(Long pedidoId);

    List<Devolucion> findByEstadoOrderByFechaSolicitudAsc(String estado);
}