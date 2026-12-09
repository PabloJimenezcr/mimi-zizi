package com.mimiyzizi.grooming.dto;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.EstadoCita;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public record CitaClienteDTO(
        Long id,
        String mascotaNombre,
        String fechaCita,
        String horaInicio,
        String horaFin,
        String estadoNombre,
        String estadoClase,
        boolean historica
) {

    private static final ZoneId ZONA_COSTA_RICA =
            ZoneId.of("America/Costa_Rica");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    public static CitaClienteDTO desde(Cita cita) {

        EstadoCita estado = cita.getEstado();

        String nombreEstado = switch (estado) {
            case PENDIENTE -> "Pendiente";
            case CONFIRMADA -> "Confirmada";
            case COMPLETADA -> "Completada";
            case CANCELADA -> "Cancelada";
        };

        String claseEstado = switch (estado) {
            case PENDIENTE -> "is-pending";
            case CONFIRMADA -> "is-confirmed";
            case COMPLETADA -> "is-completed";
            case CANCELADA -> "is-cancelled";
        };

        LocalDate hoy = LocalDate.now(ZONA_COSTA_RICA);

        boolean esHistorica = cita.getFechaCita().isBefore(hoy)
                || estado == EstadoCita.COMPLETADA
                || estado == EstadoCita.CANCELADA;

        return new CitaClienteDTO(
                cita.getId(),
                cita.getMascota().getNombre(),
                cita.getFechaCita().format(FORMATO_FECHA),
                cita.getHoraInicio().format(FORMATO_HORA),
                cita.getHoraFin().format(FORMATO_HORA),
                nombreEstado,
                claseEstado,
                esHistorica
        );
    }
}