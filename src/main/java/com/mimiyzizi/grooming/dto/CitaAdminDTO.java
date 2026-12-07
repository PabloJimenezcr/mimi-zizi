package com.mimiyzizi.grooming.dto;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.EstadoCita;

import java.time.format.DateTimeFormatter;

public record CitaAdminDTO(
                Long id,
                String nombreCliente,
                String correoCliente,
                String nombreMascota,
                String razaMascota,
                boolean tieneFoto,
                String fecha,
                String horaInicio,
                String horaFin,
                EstadoCita estado,
                String observacionesAdmin) {

        private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

        public static CitaAdminDTO desde(Cita cita) {

                String fotoNombre = cita.getMascota().getFotoNombre();

                boolean tieneFoto = fotoNombre != null
                                && !fotoNombre.isBlank();

                return new CitaAdminDTO(
                                cita.getId(),
                                cita.getUsuario().getNombreCompleto(),
                                cita.getUsuario().getCorreo(),
                                cita.getMascota().getNombre(),
                                cita.getMascota().getRaza(),
                                tieneFoto,
                                cita.getFechaCita().format(FORMATO_FECHA),
                                cita.getHoraInicio().format(FORMATO_HORA),
                                cita.getHoraFin().format(FORMATO_HORA),
                                cita.getEstado(),
                                cita.getObservacionesAdmin());
        }
}