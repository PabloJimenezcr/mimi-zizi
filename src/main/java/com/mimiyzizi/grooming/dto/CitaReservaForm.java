package com.mimiyzizi.grooming.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import jakarta.validation.constraints.Min;

import java.util.ArrayList;
import java.util.List;

public class CitaReservaForm {

    @NotNull(message = "No se ha seleccionado un horario.")
    @Positive(message = "El horario seleccionado no es válido.")
    private Long horarioId;

    @NotNull(message = "Selecciona una mascota.")
    @Positive(message = "La mascota seleccionada no es válida.")
    private Long mascotaId;

    @NotEmpty(message = "Selecciona al menos un servicio.")
    private List<@NotNull @Positive Long> serviciosIds = new ArrayList<>();

    @NotNull(message = "La cantidad de puntos no es válida.")
    @Min(value = 0, message = "La cantidad de puntos no puede ser negativa.")
    private Integer puntosAUtilizar = 0;

    public Long getHorarioId() {
        return horarioId;
    }

    public void setHorarioId(Long horarioId) {
        this.horarioId = horarioId;
    }

    public Long getMascotaId() {
        return mascotaId;
    }

    public void setMascotaId(Long mascotaId) {
        this.mascotaId = mascotaId;
    }

    public List<Long> getServiciosIds() {
        return serviciosIds;
    }

    public void setServiciosIds(List<Long> serviciosIds) {
        this.serviciosIds = serviciosIds;
    }

    public Integer getPuntosAUtilizar() {
        return puntosAUtilizar;
    }

    public void setPuntosAUtilizar(Integer puntosAUtilizar) {
        this.puntosAUtilizar = puntosAUtilizar;
    }

}