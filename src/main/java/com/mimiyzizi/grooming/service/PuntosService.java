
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

import com.mimiyzizi.grooming.dto.MovimientoPuntosClienteDTO;
import com.mimiyzizi.grooming.dto.ResumenPuntosClienteDTO;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.mimiyzizi.grooming.repository.CitaRepository;
import java.util.UUID;

@Service
public class PuntosService {

        private static final int VALOR_PUNTO = 50;
        private static final int CANJE_MINIMO = 50;

        private static final BigDecimal LIMITE_DESCUENTO = new BigDecimal("0.20");

        private static final BigDecimal MIL_COLONES = new BigDecimal("1000");

        private final MovimientoPuntosRepository movimientoRepository;
        private final UsuarioRepository usuarioRepository;
        private final CitaRepository citaRepository;

        public PuntosService(
                        MovimientoPuntosRepository movimientoRepository,
                        UsuarioRepository usuarioRepository,
                        CitaRepository citaRepository) {

                this.movimientoRepository = movimientoRepository;
                this.usuarioRepository = usuarioRepository;
                this.citaRepository = citaRepository;
        }

        @Transactional(readOnly = true)
        public long obtenerSaldo(Long clienteId) {

                Long saldo = movimientoRepository.calcularSaldo(clienteId);

                return saldo == null ? 0L : saldo;
        }

        // CONSULTAR HISTORIAL Y RESUMEN DE PUNTOS DEL CLIENTE
        @Transactional(readOnly = true)
        public ResumenPuntosClienteDTO obtenerResumenMovimientos(Long clienteId) {

                List<MovimientoPuntos> movimientos = movimientoRepository
                                .findAllByCliente_IdOrderByFechaMovimientoDescIdDesc(clienteId);

                Long saldoConsulta = movimientoRepository.calcularSaldo(clienteId);

                long saldo = saldoConsulta == null ? 0L : saldoConsulta;

                long totalAcumulado = 0L;
                long totalCanjeado = 0L;
                long totalDevuelto = 0L;

                DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

                for (MovimientoPuntos movimiento : movimientos) {

                        long cantidad = movimiento.getCantidad();

                        switch (movimiento.getTipo()) {

                                case ACUMULACION ->
                                        totalAcumulado += Math.max(0L, cantidad);

                                case CANJE ->
                                        totalCanjeado += Math.abs(cantidad);

                                case DEVOLUCION ->
                                        totalDevuelto += Math.max(0L, cantidad);

                                case AJUSTE -> {
                                        // Los ajustes se conservan en el historial
                                        // y afectan el saldo general
                                }
                        }
                }

                List<MovimientoPuntosClienteDTO> historial = movimientos
                                .stream()
                                .map(movimiento -> {

                                        String tipoNombre;
                                        String tipoClase;

                                        switch (movimiento.getTipo()) {

                                                case ACUMULACION -> {
                                                        tipoNombre = "Puntos acumulados";
                                                        tipoClase = "movement--earned";
                                                }

                                                case CANJE -> {
                                                        tipoNombre = "Canje de puntos";
                                                        tipoClase = "movement--redeemed";
                                                }

                                                case DEVOLUCION -> {
                                                        tipoNombre = "Puntos devueltos";
                                                        tipoClase = "movement--returned";
                                                }

                                                case AJUSTE -> {
                                                        tipoNombre = "Ajuste de puntos";
                                                        tipoClase = "movement--adjustment";
                                                }

                                                default -> {
                                                        tipoNombre = "Movimiento de puntos";
                                                        tipoClase = "movement--adjustment";
                                                }
                                        }

                                        long cantidad = movimiento.getCantidad();

                                        String cantidadFormateada = cantidad > 0
                                                        ? "+" + cantidad
                                                        : String.valueOf(cantidad);

                                        String fecha = movimiento.getFechaMovimiento() == null
                                                        ? "Fecha no disponible"
                                                        : movimiento.getFechaMovimiento().format(formatoFecha);

                                        String mascotaNombre = movimiento.getCita() != null
                                                        && movimiento.getCita().getMascota() != null
                                                                        ? movimiento.getCita().getMascota().getNombre()
                                                                        : "No disponible";

                                        Long citaId = movimiento.getCita() == null
                                                        ? null
                                                        : movimiento.getCita().getId();

                                        String motivo = movimiento.getMotivo() == null
                                                        || movimiento.getMotivo().isBlank()
                                                                        ? "Sin motivo registrado"
                                                                        : movimiento.getMotivo();

                                        return new MovimientoPuntosClienteDTO(
                                                        movimiento.getId(),
                                                        fecha,
                                                        tipoNombre,
                                                        tipoClase,
                                                        cantidadFormateada,
                                                        citaId,
                                                        mascotaNombre,
                                                        motivo);
                                })
                                .toList();

                long puntosFaltantes = Math.max(0L, CANJE_MINIMO - saldo);

                int progresoCanje = (int) Math.min(
                                100L,
                                Math.max(0L, saldo) * 100L / CANJE_MINIMO);

                return new ResumenPuntosClienteDTO(
                                saldo,
                                totalAcumulado,
                                totalCanjeado,
                                totalDevuelto,
                                movimientos.size(),
                                puntosFaltantes,
                                progresoCanje,
                                historial);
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

        // REGISTRAR AJUSTE MANUAL DE PUNTOS DESDE ADMINISTRACION
        @Transactional
        public long registrarAjusteAdministrativo(
                        Long citaId,
                        Integer cantidad,
                        String motivo,
                        String tokenOperacion) {

                if (cantidad == null || cantidad == 0) {
                        throw new IllegalArgumentException(
                                        "La cantidad de puntos no puede ser cero.");
                }

                if (motivo == null || motivo.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Debes indicar el motivo del ajuste.");
                }

                String motivoLimpio = motivo.trim();

                if (motivoLimpio.length() > 255) {
                        throw new IllegalArgumentException(
                                        "El motivo no puede superar los 255 caracteres.");
                }

                // Validar que el token corresponda a una operación válida.
                String token;

                try {
                        token = UUID.fromString(tokenOperacion).toString();
                } catch (RuntimeException e) {
                        throw new IllegalArgumentException(
                                        "La solicitud de ajuste no es válida.");
                }

                // Recuperar y bloquear la cita.
                Cita cita = citaRepository
                                .buscarCitaConDetallesYBloqueo(citaId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se encontró la cita seleccionada."));

                // Solo se permiten ajustes relacionados con atenciones completadas.
                if (cita.getEstado() != com.mimiyzizi.grooming.domain.EstadoCita.COMPLETADA) {
                        throw new IllegalArgumentException(
                                        "Solo se pueden ajustar puntos de citas completadas.");
                }

                // Identificar y bloquear al cliente de la cita.
                Usuario cliente = usuarioRepository
                                .buscarPorIdConBloqueo(cita.getUsuario().getId())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se pudo identificar al cliente."));

                // Clave única para evitar que el mismo formulario se procese dos veces.
                String claveEvento = "AJUSTE_ADMIN_CITA_" + citaId + "_" + token;

                if (movimientoRepository.existsByClaveEvento(claveEvento)) {
                        throw new IllegalArgumentException(
                                        "Este ajuste ya fue procesado. Actualiza la página.");
                }

                // Consultar el saldo actualizado del cliente.
                long saldoActual = obtenerSaldo(cliente.getId());

                // Evitar que un ajuste negativo genere saldo insuficiente.
                if (cantidad < 0 && Math.abs((long) cantidad) > saldoActual) {
                        throw new IllegalArgumentException(
                                        "El ajuste supera el saldo disponible del cliente.");
                }

                MovimientoPuntos movimiento = new MovimientoPuntos();

                movimiento.setCliente(cliente);
                movimiento.setCita(cita);
                movimiento.setTipo(TipoMovimientoPuntos.AJUSTE);
                movimiento.setCantidad(cantidad);
                movimiento.setValorColones(BigDecimal.ZERO);
                movimiento.setMotivo(motivoLimpio);
                movimiento.setClaveEvento(claveEvento);

                movimientoRepository.saveAndFlush(movimiento);

                // Devolver el saldo después de registrar el movimiento.
                return obtenerSaldo(cliente.getId());
        }
}
