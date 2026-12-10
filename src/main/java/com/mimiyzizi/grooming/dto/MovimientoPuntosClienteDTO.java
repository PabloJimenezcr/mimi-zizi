package com.mimiyzizi.grooming.dto;

public class MovimientoPuntosClienteDTO {

    private final Long id;
    private final String fechaMovimiento;
    private final String tipoNombre;
    private final String tipoClase;
    private final String cantidadFormateada;
    private final Long citaId;
    private final String mascotaNombre;
    private final String motivo;

    public MovimientoPuntosClienteDTO(
            Long id,
            String fechaMovimiento,
            String tipoNombre,
            String tipoClase,
            String cantidadFormateada,
            Long citaId,
            String mascotaNombre,
            String motivo) {

        this.id = id;
        this.fechaMovimiento = fechaMovimiento;
        this.tipoNombre = tipoNombre;
        this.tipoClase = tipoClase;
        this.cantidadFormateada = cantidadFormateada;
        this.citaId = citaId;
        this.mascotaNombre = mascotaNombre;
        this.motivo = motivo;
    }

    public Long getId() {
        return id;
    }

    public String getFechaMovimiento() {
        return fechaMovimiento;
    }

    public String getTipoNombre() {
        return tipoNombre;
    }

    public String getTipoClase() {
        return tipoClase;
    }

    public String getCantidadFormateada() {
        return cantidadFormateada;
    }

    public Long getCitaId() {
        return citaId;
    }

    public String getMascotaNombre() {
        return mascotaNombre;
    }

    public String getMotivo() {
        return motivo;
    }
}