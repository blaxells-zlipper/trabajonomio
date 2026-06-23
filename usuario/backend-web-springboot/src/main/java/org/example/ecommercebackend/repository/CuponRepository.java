package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.Cupon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CuponRepository extends JpaRepository<Cupon, Long> {

    Optional<Cupon> findByCodigo(String codigo);

    List<Cupon> findByActivoOrderByFechaCreacionDesc(Boolean activo);
}