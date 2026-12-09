package com.mimiyzizi.grooming.repository;

import com.mimiyzizi.grooming.domain.MovimientoPuntos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovimientoPuntosRepository
        extends JpaRepository<MovimientoPuntos, Long> {

    @Query("""
                SELECT COALESCE(SUM(m.cantidad), 0)
                FROM MovimientoPuntos m
                WHERE m.cliente.id = :clienteId
            """)
    Long calcularSaldo(@Param("clienteId") Long clienteId);

    Optional<MovimientoPuntos> findByClaveEvento(String claveEvento);

    boolean existsByClaveEvento(String claveEvento);

    List<MovimientoPuntos> findAllByCliente_IdOrderByFechaMovimientoDescIdDesc(
            Long clienteId);

    boolean existsByCita_IdAndTipo(
            Long citaId,
            com.mimiyzizi.grooming.domain.TipoMovimientoPuntos tipo);
}