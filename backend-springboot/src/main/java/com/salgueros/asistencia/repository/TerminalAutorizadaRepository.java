package com.salgueros.asistencia.repository;

import com.salgueros.asistencia.model.TerminalAutorizada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TerminalAutorizadaRepository extends JpaRepository<TerminalAutorizada, Long> {
    Optional<TerminalAutorizada> findByCodigoActivacion(String codigoActivacion);
    Optional<TerminalAutorizada> findByTokenSesionAndUsadoTrue(String tokenSesion);
}
