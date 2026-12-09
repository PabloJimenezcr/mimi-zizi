
package com.mimiyzizi.grooming.service;

import java.time.LocalDate;

public record PuntosAcumuladosEvent(
    String nombreCliente,
    String correoCliente,
    String nombreMascota,
    Long citaId,
    int puntosObtenidos,
    long nuevoSaldo,
    LocalDate fechaCita
) {}
