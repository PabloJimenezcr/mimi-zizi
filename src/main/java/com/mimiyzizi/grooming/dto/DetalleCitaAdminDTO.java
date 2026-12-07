package com.mimiyzizi.grooming.dto;

import com.mimiyzizi.grooming.domain.DetalleCita;

import java.math.BigDecimal;

public record DetalleCitaAdminDTO(
        String nombreServicio,
        String descripcionServicio,
        Integer duracionMinutos,
        BigDecimal precioAplicado) {

    public static DetalleCitaAdminDTO desde(DetalleCita detalle) {

        return new DetalleCitaAdminDTO(
                detalle.getServicio().getNombre(),
                detalle.getServicio().getDescripcion(),
                detalle.getServicio().getDuracionMinutos(),
                detalle.getPrecioAplicado());
    }
}