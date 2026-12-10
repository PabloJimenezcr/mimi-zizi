package com.mimiyzizi.grooming.controllers;

import com.mimiyzizi.grooming.domain.Cita;
import com.mimiyzizi.grooming.domain.EstadoCita;
import com.mimiyzizi.grooming.domain.Usuario;
import com.mimiyzizi.grooming.dto.CitaAdminDTO;
import com.mimiyzizi.grooming.repository.CitaRepository;
import com.mimiyzizi.grooming.repository.UsuarioRepository;
import com.mimiyzizi.grooming.service.CitaService;
import com.mimiyzizi.grooming.service.MascotaFotoService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.mimiyzizi.grooming.service.PuntosService;
import java.util.UUID;
import java.time.format.DateTimeFormatter;
import com.mimiyzizi.grooming.dto.DetalleCitaAdminDTO;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/admin/citas")
public class CitaAdminController {

        private static final int TAMANO_PAGINA = 8;

        private static final ZoneId ZONA_COSTA_RICA = ZoneId.of("America/Costa_Rica");

        private final CitaService citaService;
        private final UsuarioRepository usuarioRepository;
        private final CitaRepository citaRepository;
        private final MascotaFotoService mascotaFotoService;
        private final PuntosService puntosService;

        public CitaAdminController(
                        CitaService citaService,
                        UsuarioRepository usuarioRepository,
                        CitaRepository citaRepository,
                        MascotaFotoService mascotaFotoService,
                        PuntosService puntosService) {

                this.citaService = citaService;
                this.usuarioRepository = usuarioRepository;
                this.citaRepository = citaRepository;
                this.mascotaFotoService = mascotaFotoService;
                this.puntosService = puntosService;
        }

        // LISTAR CITAS CON FILTROS Y PAGINACIÓN
        @GetMapping
        public String listarCitas(
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,

                        @RequestParam(required = false) EstadoCita estadoFiltro,

                        @RequestParam(defaultValue = "") String q,

                        @RequestParam(defaultValue = "0") int page,

                        Authentication authentication,
                        Model model) {

                String busqueda = q.trim();
                int paginaSolicitada = Math.max(page, 0);

                Pageable pageable = crearPaginacion(paginaSolicitada);

                Page<CitaAdminDTO> paginaCitas = citaService.buscarCitasAdministracion(
                                fecha,
                                estadoFiltro,
                                busqueda,
                                pageable);

                // Ajustar si la página solicitada ya no existe.
                if (paginaCitas.getTotalPages() > 0
                                && paginaSolicitada >= paginaCitas.getTotalPages()) {

                        paginaSolicitada = paginaCitas.getTotalPages() - 1;

                        pageable = crearPaginacion(paginaSolicitada);

                        paginaCitas = citaService.buscarCitasAdministracion(
                                        fecha,
                                        estadoFiltro,
                                        busqueda,
                                        pageable);
                }

                Usuario administrador = usuarioRepository
                                .findByCorreoIgnoreCase(authentication.getName())
                                .orElse(null);

                String nombreAdministrador = administrador != null
                                ? administrador.getNombreCompleto()
                                : "Administrador";

                long desde = paginaCitas.getTotalElements() == 0
                                ? 0
                                : (long) paginaCitas.getNumber() * TAMANO_PAGINA + 1;

                long hasta = desde == 0
                                ? 0
                                : desde + paginaCitas.getNumberOfElements() - 1;

                LocalDate hoy = LocalDate.now(ZONA_COSTA_RICA);

                model.addAttribute("citas", paginaCitas.getContent());
                model.addAttribute("totalCitas", paginaCitas.getTotalElements());

                model.addAttribute("paginaActual", paginaCitas.getNumber());
                model.addAttribute("totalPaginas", paginaCitas.getTotalPages());

                model.addAttribute("hayAnterior", paginaCitas.hasPrevious());
                model.addAttribute("haySiguiente", paginaCitas.hasNext());

                model.addAttribute("desde", desde);
                model.addAttribute("hasta", hasta);

                model.addAttribute("fechaFiltro", fecha);
                model.addAttribute(
                                "estadoFiltro",
                                estadoFiltro != null ? estadoFiltro.name() : "");

                model.addAttribute("busqueda", busqueda);
                model.addAttribute("estadosCita", EstadoCita.values());

                model.addAttribute("fechaHoy", hoy);
                model.addAttribute("fechaManana", hoy.plusDays(1));

                model.addAttribute("nombreAdministrador", nombreAdministrador);
                model.addAttribute("paginaAdmin", "citas");

                return "admin/citas/listado";
        }

        // ACTUALIZAR ESTADO Y OBSERVACIONES
        @PostMapping("/{id}/estado")
        public String actualizarEstado(
                        @PathVariable Long id,

                        @RequestParam EstadoCita estado,

                        @RequestParam(required = false) String observacionesAdmin,

                        @RequestParam(required = false) String fechaFiltro,

                        @RequestParam(required = false) String estadoFiltro,

                        @RequestParam(defaultValue = "") String q,

                        @RequestParam(defaultValue = "0") int page,

                        RedirectAttributes redirectAttributes) {

                try {

                        citaService.actualizarEstado(
                                        id,
                                        estado,
                                        observacionesAdmin);

                        redirectAttributes.addFlashAttribute(
                                        "mensajeExito",
                                        "La cita se actualizó correctamente.");

                } catch (IllegalArgumentException e) {

                        redirectAttributes.addFlashAttribute(
                                        "mensajeError",
                                        e.getMessage());
                }

                // Conservar los filtros después de guardar.
                if (fechaFiltro != null && !fechaFiltro.isBlank()) {
                        redirectAttributes.addAttribute("fecha", fechaFiltro);
                }

                if (estadoFiltro != null && !estadoFiltro.isBlank()) {
                        redirectAttributes.addAttribute("estadoFiltro", estadoFiltro);
                }

                if (!q.isBlank()) {
                        redirectAttributes.addAttribute("q", q);
                }

                if (page > 0) {
                        redirectAttributes.addAttribute("page", page);
                }

                return "redirect:/admin/citas";
        }

        // MOSTRAR FOTOGRAFÍA DE LA MASCOTA PARA ADMINISTRACIÓN
        @GetMapping("/{id}/mascota/foto")
        public ResponseEntity<Resource> mostrarFotoMascota(
                        @PathVariable Long id) {

                Cita cita = citaRepository
                                .buscarCitaConMascotaPorId(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "No se encontró la cita."));

                String nombreArchivo = cita.getMascota().getFotoNombre();

                if (nombreArchivo == null || nombreArchivo.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "La mascota no tiene una fotografía.");
                }

                try {

                        Path ruta = mascotaFotoService.obtenerRuta(nombreArchivo);

                        Resource recurso = new FileSystemResource(ruta);

                        MediaType tipo = nombreArchivo.endsWith(".png")
                                        ? MediaType.IMAGE_PNG
                                        : MediaType.IMAGE_JPEG;

                        return ResponseEntity.ok()
                                        .contentType(tipo)
                                        .cacheControl(CacheControl.noStore().cachePrivate())
                                        .header("X-Content-Type-Options", "nosniff")
                                        .body(recurso);

                } catch (IllegalArgumentException e) {

                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "La fotografía no está disponible.");
                }
        }

        // CONFIGURACIÓN DE PAGINACIÓN
        private Pageable crearPaginacion(int pagina) {

                return PageRequest.of(
                                pagina,
                                TAMANO_PAGINA,
                                Sort.by(
                                                Sort.Order.desc("fechaCita"),
                                                Sort.Order.asc("horaInicio")));
        }

        // CONSULTAR SERVICIOS ASOCIADOS A UNA CITA
        @GetMapping("/{id}/servicios")
        @ResponseBody
        public List<DetalleCitaAdminDTO> listarServiciosCita(
                        @PathVariable Long id) {

                return citaService.listarServiciosDeCita(id);
        }

        // MOSTRAR FORMULARIO PARA AJUSTAR PUNTOS DE UNA CITA
        @GetMapping("/{id}/puntos")
        public String mostrarFormularioAjustePuntos(
                        @PathVariable Long id,
                        Model model) {

                Cita cita = citaRepository
                                .buscarCitaParaAjustePuntos(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "No se encontró la cita."));

                if (cita.getEstado() != EstadoCita.COMPLETADA) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Solo se pueden ajustar puntos de citas completadas.");
                }

                long saldoActual = puntosService.obtenerSaldo(
                                cita.getUsuario().getId());

                model.addAttribute("cita", cita);
                model.addAttribute("saldoActual", saldoActual);
                model.addAttribute("tokenOperacion", UUID.randomUUID().toString());
                model.addAttribute("paginaAdmin", "citas");

                model.addAttribute(
                                "fechaCita",
                                cita.getFechaCita().format(
                                                DateTimeFormatter.ofPattern("dd/MM/yyyy")));

                return "admin/citas/puntos";
        }

        // REGISTRAR AJUSTE MANUAL DE PUNTOS
        @PostMapping("/{id}/puntos")
        public String registrarAjustePuntos(
                        @PathVariable Long id,

                        @RequestParam Integer cantidad,

                        @RequestParam String motivo,

                        @RequestParam String tokenOperacion,

                        RedirectAttributes redirectAttributes) {

                try {

                        long nuevoSaldo = puntosService.registrarAjusteAdministrativo(
                                        id,
                                        cantidad,
                                        motivo,
                                        tokenOperacion);

                        redirectAttributes.addFlashAttribute(
                                        "mensajeExito",
                                        "Movimiento registrado correctamente. Nuevo saldo del cliente: "
                                                        + nuevoSaldo + " puntos.");

                        return "redirect:/admin/citas";

                } catch (IllegalArgumentException e) {

                        redirectAttributes.addFlashAttribute(
                                        "mensajeError",
                                        e.getMessage());

                        return "redirect:/admin/citas/" + id + "/puntos";
                }
        }
}