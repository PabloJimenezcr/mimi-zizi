
package com.mimiyzizi.grooming.service;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.DetalleCita;
import com.mimiyzizi.grooming.domain.MovimientoPuntos;
import com.mimiyzizi.grooming.domain.TipoMovimientoPuntos;
import com.mimiyzizi.grooming.domain.Usuario;

import com.mimiyzizi.grooming.repository.MovimientoPuntosRepository;
import com.mimiyzizi.grooming.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PuntosService {

    private static final int VALOR_PUNTO = 50;
    private static final int CANJE_MINIMO = 50;

    private static final BigDecimal LIMITE_DESCUENTO = new BigDecimal("0.20");

    private static final BigDecimal MIL_COLONES = new BigDecimal("1000");

    private final MovimientoPuntosRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;

    public PuntosService(
            MovimientoPuntosRepository movimientoRepository,
            UsuarioRepository usuarioRepository) {

        this.movimientoRepository = movimientoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public long obtenerSaldo(Long clienteId) {

        Long saldo = movimientoRepository.calcularSaldo(clienteId);

        return saldo == null ? 0L : saldo;
    }

    // REGISTRAR CANJE
    @Transactional
    public void registrarCanje(
            Usuario cliente,
            Cita cita,
            Integer puntosSolicitados,
            BigDecimal subtotal) {

        int puntos = puntosSolicitados == null
                ? 0
                : puntosSolicitados;

        if (puntos == 0) {
            return;
        }

        if (puntos < CANJE_MINIMO) {
            throw new IllegalArgumentException(
                    "El canje mínimo es de 50 puntos.");
        }

        if (subtotal == null || subtotal.signum() <= 0) {
            throw new IllegalArgumentException(
                    "No se puede aplicar puntos a este importe.");
        }

        Usuario clienteBloqueado = usuarioRepository
                .buscarPorIdConBloqueo(cliente.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se pudo identificar tu cuenta."));

        String clave = "CANJE_CITA_" + cita.getId();

        if (movimientoRepository.existsByClaveEvento(clave)) {
            throw new IllegalArgumentException(
                    "Los puntos ya fueron aplicados a esta reserva.");
        }

        long saldo = obtenerSaldo(clienteBloqueado.getId());

        if (puntos > saldo) {
            throw new IllegalArgumentException(
                    "No tienes suficientes puntos para este canje.");
        }

        BigDecimal descuento = BigDecimal.valueOf(puntos)
                .multiply(BigDecimal.valueOf(VALOR_PUNTO))
                .setScale(2, RoundingMode.UNNECESSARY);

        BigDecimal descuentoMaximo = subtotal
                .multiply(LIMITE_DESCUENTO)
                .setScale(2, RoundingMode.DOWN);

        if (descuento.compareTo(descuentoMaximo) > 0) {
            throw new IllegalArgumentException(
                    "El canje supera el límite permitido del 20% de la reserva.");
        }

        if (descuento.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException(
                    "El descuento no puede superar el importe de los servicios.");
        }

        MovimientoPuntos movimiento = new MovimientoPuntos();

        movimiento.setCliente(clienteBloqueado);
        movimiento.setCita(cita);
        movimiento.setTipo(TipoMovimientoPuntos.CANJE);
        movimiento.setCantidad(-puntos);
        movimiento.setValorColones(descuento);
        movimiento.setMotivo(
                "Canje de puntos aplicado a la reserva #" + cita.getId());
        movimiento.setClaveEvento(clave);

        movimientoRepository.save(movimiento);
    }

    // ACUMULAR PUNTOS POR ATENCION COMPLETADA
    @Transactional
    public int registrarAcumulacion(Cita cita) {

        Usuario cliente = usuarioRepository
                .buscarPorIdConBloqueo(cita.getUsuario().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se pudo identificar al cliente de la cita."));

        String clave = "ACUMULACION_CITA_" + cita.getId();

        if (movimientoRepository.existsByClaveEvento(clave)) {
            return 0;
        }

        BigDecimal subtotal = cita.getDetalles()
                .stream()
                .map(DetalleCita::getPrecioAplicado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (subtotal.signum() <= 0) {
            return 0;
        }

        MovimientoPuntos canje = movimientoRepository
                .findByClaveEvento("CANJE_CITA_" + cita.getId())
                .orElse(null);

        BigDecimal descuentoAplicado = canje == null
                ? BigDecimal.ZERO
                : canje.getValorColones();

        BigDecimal importeElegible = subtotal.subtract(
                descuentoAplicado);

        if (importeElegible.signum() <= 0) {
            return 0;
        }

        int puntos = importeElegible
                .divide(MIL_COLONES, 0, RoundingMode.DOWN)
                .intValueExact();

        if (puntos <= 0) {
            return 0;
        }

        MovimientoPuntos movimiento = new MovimientoPuntos();

        movimiento.setCliente(cliente);
        movimiento.setCita(cita);
        movimiento.setTipo(TipoMovimientoPuntos.ACUMULACION);
        movimiento.setCantidad(puntos);
        movimiento.setValorColones(importeElegible);
        movimiento.setMotivo(
                "Puntos acumulados por completar la atención de la reserva #"
                        + cita.getId());
        movimiento.setClaveEvento(clave);

        movimientoRepository.save(movimiento);

        return puntos;
    }

    // DEVOLVER PUNTOS CUANDO SE CANCELA UNA RESERVA
    @Transactional
    public int devolverCanje(Cita cita) {

        String claveCanje = "CANJE_CITA_" + cita.getId();
        String claveDevolucion = "DEVOLUCION_CITA_" + cita.getId();

        MovimientoPuntos canje = movimientoRepository
                .findByClaveEvento(claveCanje)
                .orElse(null);

        if (canje == null) {
            return 0;
        }

        Usuario cliente = usuarioRepository
                .buscarPorIdConBloqueo(cita.getUsuario().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se pudo identificar al cliente."));

        if (movimientoRepository.existsByClaveEvento(claveDevolucion)) {
            return 0;
        }

        int puntosDevueltos = Math.abs(canje.getCantidad());

        MovimientoPuntos devolucion = new MovimientoPuntos();

        devolucion.setCliente(cliente);
        devolucion.setCita(cita);
        devolucion.setTipo(TipoMovimientoPuntos.DEVOLUCION);
        devolucion.setCantidad(puntosDevueltos);
        devolucion.setValorColones(canje.getValorColones());
        devolucion.setMotivo(
                "Devolución de puntos por cancelación de la reserva #"
                        + cita.getId());
        devolucion.setClaveEvento(claveDevolucion);

        movimientoRepository.save(devolucion);

        return puntosDevueltos;
    }
}
