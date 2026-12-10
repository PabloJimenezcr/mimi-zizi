package com.mimiyzizi.grooming.dto;

import java.util.List;

public class ResumenPuntosClienteDTO {

    private final long saldoActual;
    private final long totalAcumulado;
    private final long totalCanjeado;
    private final long totalDevuelto;
    private final long totalMovimientos;
    private final long puntosFaltantes;
    private final int progresoCanje;
    private final List<MovimientoPuntosClienteDTO> movimientos;

    public ResumenPuntosClienteDTO(
            long saldoActual,
            long totalAcumulado,
            long totalCanjeado,
            long totalDevuelto,
            long totalMovimientos,
            long puntosFaltantes,
            int progresoCanje,
            List<MovimientoPuntosClienteDTO> movimientos) {

        this.saldoActual = saldoActual;
        this.totalAcumulado = totalAcumulado;
        this.totalCanjeado = totalCanjeado;
        this.totalDevuelto = totalDevuelto;
        this.totalMovimientos = totalMovimientos;
        this.puntosFaltantes = puntosFaltantes;
        this.progresoCanje = progresoCanje;
        this.movimientos = List.copyOf(movimientos);
    }

    public long getSaldoActual() {
        return saldoActual;
    }

    public long getTotalAcumulado() {
        return totalAcumulado;
    }

    public long getTotalCanjeado() {
        return totalCanjeado;
    }

    public long getTotalDevuelto() {
        return totalDevuelto;
    }

    public long getTotalMovimientos() {
        return totalMovimientos;
    }

    public long getPuntosFaltantes() {
        return puntosFaltantes;
    }

    public int getProgresoCanje() {
        return progresoCanje;
    }

    public List<MovimientoPuntosClienteDTO> getMovimientos() {
        return movimientos;
    }
}