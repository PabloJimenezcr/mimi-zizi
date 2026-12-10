
package com.mimiyzizi.grooming.repository;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.EstadoCita;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long> {

        // Contar las citas de un horario, excluyendo las canceladas.
        long countByHorario_IdAndEstadoNot(
                        Long horarioId,
                        EstadoCita estado);

        // Contar todas las citas asociadas a un horario, incluidas las canceladas.
        long countByHorario_Id(Long horarioId);

        // Buscar una cita específica que pertenezca al cliente.
        // También carga la mascota para mostrarla en la confirmación.
        @EntityGraph(attributePaths = { "mascota" })
        Optional<Cita> findByIdAndUsuario_Id(
                        Long id,
                        Long usuarioId);

        // Consultar todas las citas del cliente autenticado.
        @EntityGraph(attributePaths = { "mascota" })
        List<Cita> findAllByUsuario_IdOrderByFechaCitaDescHoraInicioDesc(
                        Long usuarioId);

        // Consultar todas las citas para administración.
        // Se conserva para mantener compatibilidad con el método anterior
        // listarCitasAdministracion() de CitaService.
        @EntityGraph(attributePaths = { "usuario", "mascota" })
        List<Cita> findAllByOrderByFechaCitaDescHoraInicioDesc();

        // Buscar citas administrativas por fecha, estado y cliente o mascota.
        // La consulta utiliza paginación desde la base de datos.
        @EntityGraph(attributePaths = { "usuario", "mascota" })
        @Query("""
                        SELECT c
                        FROM Cita c
                        WHERE (:fecha IS NULL OR c.fechaCita = :fecha)
                          AND (:estado IS NULL OR c.estado = :estado)
                          AND (
                                :busqueda IS NULL
                                OR LOWER(c.usuario.nombreCompleto)
                                    LIKE LOWER(CONCAT('%', :busqueda, '%'))
                                OR LOWER(c.usuario.correo)
                                    LIKE LOWER(CONCAT('%', :busqueda, '%'))
                                OR LOWER(c.mascota.nombre)
                                    LIKE LOWER(CONCAT('%', :busqueda, '%'))
                              )
                        """)
        Page<Cita> buscarParaAdministracion(
                        @Param("fecha") LocalDate fecha,
                        @Param("estado") EstadoCita estado,
                        @Param("busqueda") String busqueda,
                        Pageable pageable);

        // Buscar una cita específica cargando su mascota.
        // Se utiliza para recuperar la fotografía desde administración.
        @EntityGraph(attributePaths = { "mascota" })
        @Query("""
                        SELECT c
                        FROM Cita c
                        WHERE c.id = :id
                        """)
        Optional<Cita> buscarCitaConMascotaPorId(
                        @Param("id") Long id);

        // Recuperar los servicios asociados a una cita.
        @EntityGraph(attributePaths = { "detalles", "detalles.servicio" })
        @Query("""
                        SELECT c
                        FROM Cita c
                        WHERE c.id = :id
                        """)
        Optional<Cita> buscarCitaConDetallesPorId(
                        @Param("id") Long id);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @EntityGraph(attributePaths = {
                        "usuario",
                        "mascota",
                        "detalles"
        })
        @Query("""
                            SELECT c
                            FROM Cita c
                            WHERE c.id = :id
                        """)
        Optional<Cita> buscarCitaConDetallesYBloqueo(
                        @Param("id") Long id);

        // Buscar una cita con su cliente y mascota para registrar ajustes de puntos.
        @EntityGraph(attributePaths = {
                        "usuario",
                        "mascota"
        })
        @Query("""
                        SELECT c
                        FROM Cita c
                        WHERE c.id = :id
                        """)
        Optional<Cita> buscarCitaParaAjustePuntos(
                        @Param("id") Long id);

}
