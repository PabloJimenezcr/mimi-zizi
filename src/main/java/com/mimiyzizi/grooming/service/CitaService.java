package com.mimiyzizi.grooming.service;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.DetalleCita;
import com.mimiyzizi.grooming.domain.EstadoCita;
import com.mimiyzizi.grooming.domain.Horario;
import com.mimiyzizi.grooming.domain.Mascota;
import com.mimiyzizi.grooming.domain.Servicio;
import com.mimiyzizi.grooming.domain.Usuario;
import com.mimiyzizi.grooming.dto.CitaReservaForm;
import com.mimiyzizi.grooming.repository.CitaRepository;
import com.mimiyzizi.grooming.repository.HorarioRepository;
import com.mimiyzizi.grooming.repository.MascotaRepository;
import com.mimiyzizi.grooming.repository.ServicioRepository;
import com.mimiyzizi.grooming.repository.UsuarioRepository;

import com.mimiyzizi.grooming.dto.CitaClienteDTO;
import com.mimiyzizi.grooming.dto.CitaAdminDTO;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import com.mimiyzizi.grooming.dto.DetalleCitaAdminDTO;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import com.mimiyzizi.grooming.service.PuntosService;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;

@Service
public class CitaService {

        private static final ZoneId ZONA_COSTA_RICA = ZoneId.of("America/Costa_Rica");

        private final CitaRepository citaRepository;
        private final HorarioRepository horarioRepository;
        private final UsuarioRepository usuarioRepository;
        private final MascotaRepository mascotaRepository;
        private final ServicioRepository servicioRepository;
        private final PuntosService puntosService;
        private final ApplicationEventPublisher eventPublisher;

        public CitaService(
                        CitaRepository citaRepository,
                        HorarioRepository horarioRepository,
                        UsuarioRepository usuarioRepository,
                        MascotaRepository mascotaRepository,
                        ServicioRepository servicioRepository,
                        PuntosService puntosService,
                        ApplicationEventPublisher eventPublisher) {

                this.citaRepository = citaRepository;
                this.horarioRepository = horarioRepository;
                this.usuarioRepository = usuarioRepository;
                this.mascotaRepository = mascotaRepository;
                this.servicioRepository = servicioRepository;
                this.puntosService = puntosService;
                this.eventPublisher = eventPublisher;
        }

        /**
         * Comprueba que el horario se pueda ofrecer al cliente.
         */
        @Transactional(readOnly = true)
        public Horario obtenerHorarioDisponible(Long horarioId) {

                Horario horario = horarioRepository.findById(horarioId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "El horario solicitado no existe."));

                validarHorarioVigente(horario);

                long citasRegistradas = citaRepository.countByHorario_IdAndEstadoNot(
                                horario.getId(),
                                EstadoCita.CANCELADA);

                if (citasRegistradas >= horario.getCapacidad()) {
                        throw new IllegalArgumentException(
                                        "Este horario ya no tiene espacios disponibles. "
                                                        + "Selecciona otra jornada.");
                }

                return horario;
        }

        /**
         * Registra una nueva cita y sus servicios.
         */

        @Transactional(isolation = Isolation.READ_COMMITTED)
        public Long crearReserva(String correoCliente, CitaReservaForm formulario) {

                Usuario usuario = usuarioRepository
                                .findByCorreoIgnoreCase(correoCliente)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se pudo identificar tu cuenta."));

                /*
                 * Bloqueamos el horario dentro de la transacción.
                 * Así evitamos superar su capacidad si llegan dos reservas
                 * al mismo tiempo.
                 */
                Horario horario = horarioRepository
                                .buscarPorIdConBloqueo(formulario.getHorarioId())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "El horario seleccionado ya no existe."));

                validarHorarioVigente(horario);

                long citasRegistradas = citaRepository.countByHorario_IdAndEstadoNot(
                                horario.getId(),
                                EstadoCita.CANCELADA);

                if (citasRegistradas >= horario.getCapacidad()) {
                        throw new IllegalArgumentException(
                                        "Lo sentimos, otra persona acaba de ocupar "
                                                        + "el último espacio de este horario. "
                                                        + "Selecciona otra fecha.");
                }

                /*
                 * La mascota debe pertenecer al cliente autenticado.
                 */
                Mascota mascota = mascotaRepository
                                .findByIdAndUsuario_Id(
                                                formulario.getMascotaId(),
                                                usuario.getId())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "La mascota seleccionada no pertenece "
                                                                + "a tu cuenta."));

                /*
                 * Elimina posibles identificadores duplicados.
                 */
                List<Long> idsServicios = new LinkedHashSet<>(
                                formulario.getServiciosIds()).stream().toList();

                if (idsServicios.size() != formulario.getServiciosIds().size()) {
                        throw new IllegalArgumentException(
                                        "Hay servicios repetidos en tu selección.");
                }

                /*
                 * Recuperamos exclusivamente los servicios activos.
                 */
                List<Servicio> servicios = servicioRepository.findAllByIdInAndActivoTrue(idsServicios);

                if (servicios.size() != idsServicios.size()) {
                        throw new IllegalArgumentException(
                                        "Uno de los servicios seleccionados ya no está disponible. "
                                                        + "Actualiza tu selección.");
                }

                /*
                 * Creamos la cita y guardamos una copia de la fecha
                 * y las horas del horario seleccionado.
                 */
                Cita cita = new Cita();

                cita.setUsuario(usuario);
                cita.setMascota(mascota);
                cita.setHorario(horario);
                cita.setFechaCita(horario.getFecha());
                cita.setHoraInicio(horario.getHoraInicio());
                cita.setHoraFin(horario.getHoraFin());
                cita.setEstado(EstadoCita.PENDIENTE);

                /*
                 * Guardamos el precio actual de cada servicio.
                 * El valor se obtiene desde la base de datos,
                 * nunca desde el formulario del cliente.
                 */
                for (Servicio servicio : servicios) {

                        DetalleCita detalle = new DetalleCita();

                        detalle.setServicio(servicio);
                        detalle.setPrecioAplicado(servicio.getPrecio());

                        cita.agregarDetalle(detalle);
                }

                Cita citaGuardada = citaRepository.save(cita);

                BigDecimal subtotal = citaGuardada.getDetalles()
                                .stream()
                                .map(DetalleCita::getPrecioAplicado)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                puntosService.registrarCanje(
                                usuario,
                                citaGuardada,
                                formulario.getPuntosAUtilizar(),
                                subtotal);

                return citaGuardada.getId();
        }

        @Transactional(readOnly = true)
        public List<CitaClienteDTO> listarCitasCliente(String correoCliente) {

                Usuario usuario = usuarioRepository
                                .findByCorreoIgnoreCase(correoCliente)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se pudo identificar tu cuenta."));

                return citaRepository
                                .findAllByUsuario_IdOrderByFechaCitaDescHoraInicioDesc(
                                                usuario.getId())
                                .stream()
                                .map(CitaClienteDTO::desde)
                                .toList();
        }

        // CONSULTAR TODAS LAS CITAS PARA ADMINISTRACIÓN
        @Transactional(readOnly = true)
        public List<CitaAdminDTO> listarCitasAdministracion() {

                return citaRepository
                                .findAllByOrderByFechaCitaDescHoraInicioDesc()
                                .stream()
                                .map(CitaAdminDTO::desde)
                                .toList();
        }

        // CONSULTAR LOS SERVICIOS DE UNA CITA
        @Transactional(readOnly = true)
        public List<DetalleCitaAdminDTO> listarServiciosDeCita(Long citaId) {

                Cita cita = citaRepository
                                .buscarCitaConDetallesPorId(citaId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se encontró la cita solicitada."));

                return cita.getDetalles()
                                .stream()
                                .map(DetalleCitaAdminDTO::desde)
                                .toList();
        }

        // CONSULTAR CITAS ADMINISTRATIVAS CON FILTROS Y PAGINACIÓN
        @Transactional(readOnly = true)
        public Page<CitaAdminDTO> buscarCitasAdministracion(
                        LocalDate fecha,
                        EstadoCita estado,
                        String busqueda,
                        Pageable pageable) {

                String filtro = busqueda == null || busqueda.isBlank()
                                ? null
                                : busqueda.trim();

                return citaRepository
                                .buscarParaAdministracion(
                                                fecha,
                                                estado,
                                                filtro,
                                                pageable)
                                .map(CitaAdminDTO::desde);
        }

        // ACTUALIZAR ESTADO Y OBSERVACIONES Y PUNTOS

        @Transactional
        public void actualizarEstado(
                        Long citaId,
                        EstadoCita nuevoEstado,
                        String observacionesAdmin) {

                if (nuevoEstado == null) {
                        throw new IllegalArgumentException(
                                        "Debes seleccionar un estado.");
                }

                Cita cita = citaRepository
                                .buscarCitaConDetallesPorId(citaId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "No se encontró la cita solicitada."));

                EstadoCita estadoAnterior = cita.getEstado();

                if (estadoAnterior == EstadoCita.COMPLETADA
                                && nuevoEstado != EstadoCita.COMPLETADA) {

                        throw new IllegalArgumentException(
                                        "Una atención completada no puede cambiar de estado.");
                }

                if (estadoAnterior == EstadoCita.CANCELADA
                                && nuevoEstado != EstadoCita.CANCELADA) {

                        throw new IllegalArgumentException(
                                        "Una cita cancelada no puede reactivarse. Registra una nueva reserva.");
                }

                String observaciones = observacionesAdmin == null
                                ? ""
                                : observacionesAdmin.trim();

                if (observaciones.length() > 500) {
                        throw new IllegalArgumentException(
                                        "Las observaciones no pueden superar los 500 caracteres.");
                }

                cita.setEstado(nuevoEstado);

                cita.setObservacionesAdmin(
                                observaciones.isBlank() ? null : observaciones);

                citaRepository.save(cita);

                // Devolver los puntos utilizados si la cita se cancela.
                if (estadoAnterior != EstadoCita.CANCELADA
                                && nuevoEstado == EstadoCita.CANCELADA) {

                        puntosService.devolverCanje(cita);
                }

                // Acumular puntos cuando la atención se completa por primera vez.
                if (estadoAnterior != EstadoCita.COMPLETADA
                                && nuevoEstado == EstadoCita.COMPLETADA) {

                        int puntosObtenidos = puntosService.registrarAcumulacion(cita);

                        if (puntosObtenidos > 0) {

                                long nuevoSaldo = puntosService.obtenerSaldo(
                                                cita.getUsuario().getId());

                                eventPublisher.publishEvent(
                                                new PuntosAcumuladosEvent(
                                                                cita.getUsuario().getNombreCompleto(),
                                                                cita.getUsuario().getCorreo(),
                                                                cita.getMascota().getNombre(),
                                                                cita.getId(),
                                                                puntosObtenidos,
                                                                nuevoSaldo,
                                                                cita.getFechaCita()));
                        }
                }
        }

        /**
         * Validaciones del horario en la zona horaria de Costa Rica.
         */

        private void validarHorarioVigente(Horario horario) {

                if (!horario.isHabilitado()) {
                        throw new IllegalArgumentException(
                                        "Este horario ya no está habilitado.");
                }

                LocalDate hoy = LocalDate.now(ZONA_COSTA_RICA);
                LocalTime horaActual = LocalTime.now(ZONA_COSTA_RICA);

                boolean esFuturo = horario.getFecha().isAfter(hoy)
                                || (horario.getFecha().isEqual(hoy)
                                                && horario.getHoraInicio().isAfter(horaActual));

                if (!esFuturo) {
                        throw new IllegalArgumentException(
                                        "Este horario ya pasó. Selecciona una fecha futura.");
                }
        }

}