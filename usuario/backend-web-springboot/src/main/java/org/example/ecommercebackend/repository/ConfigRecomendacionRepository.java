package org.example.ecommercebackend.repository;

import org.example.ecommercebackend.model.ConfigRecomendacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigRecomendacionRepository extends JpaRepository<ConfigRecomendacion, Long> {
    // findById(1L) para obtener la config singleton
}