package com.mimiyzizi.grooming.controllers;

import com.mimiyzizi.grooming.domain.Usuario;
import com.mimiyzizi.grooming.dto.UsuarioAdminDTO;
import com.mimiyzizi.grooming.dto.UsuarioAdminForm;
import com.mimiyzizi.grooming.repository.UsuarioRepository;
import com.mimiyzizi.grooming.service.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class UsuarioAdminController {

    private static final int TAMANO_PAGINA = 10;

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    public UsuarioAdminController(
            UsuarioRepository usuarioRepository,
            UsuarioService usuarioService) {

        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
    }

    // LISTAR USUARIOS
    @GetMapping
    public String listarUsuarios(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication,
            Model model) {

        String busqueda = q.trim();
        int paginaSolicitada = Math.max(page, 0);

        Pageable pageable = PageRequest.of(
                paginaSolicitada,
                TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaRegistro")
        );

        Page<Usuario> paginaUsuarios;

        if (busqueda.isBlank()) {
            paginaUsuarios = usuarioRepository.findAll(pageable);
        } else {
            paginaUsuarios = usuarioRepository
                    .findByNombreCompletoContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrTelefonoContainingIgnoreCase(
                            busqueda,
                            busqueda,
                            busqueda,
                            pageable
                    );
        }

        if (paginaUsuarios.getTotalPages() > 0
                && paginaSolicitada >= paginaUsuarios.getTotalPages()) {

            paginaSolicitada = paginaUsuarios.getTotalPages() - 1;

            pageable = PageRequest.of(
                    paginaSolicitada,
                    TAMANO_PAGINA,
                    Sort.by(Sort.Direction.DESC, "fechaRegistro")
            );

            if (busqueda.isBlank()) {
                paginaUsuarios = usuarioRepository.findAll(pageable);
            } else {
                paginaUsuarios = usuarioRepository
                        .findByNombreCompletoContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrTelefonoContainingIgnoreCase(
                                busqueda,
                                busqueda,
                                busqueda,
                                pageable
                        );
            }
        }

        model.addAttribute(
                "usuarios",
                paginaUsuarios.getContent()
                        .stream()
                        .map(UsuarioAdminDTO::desde)
                        .toList()
        );

        agregarDatosListado(paginaUsuarios, busqueda, authentication, model);

        return "admin/usuarios";
    }

    // MOSTRAR FORMULARIO DE EDICIÓN
    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {

        try {
            model.addAttribute(
                    "usuarioForm",
                    usuarioService.obtenerFormularioAdministracion(id)
            );

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontró el usuario."
            );
        }

        model.addAttribute("usuarioId", id);
        prepararFormulario(authentication, model);

        return "admin/usuario-formulario";
    }

    // ACTUALIZAR USUARIO
    @PostMapping("/{id}")
    public String actualizarUsuario(
            @PathVariable Long id,
            @Valid @ModelAttribute("usuarioForm") UsuarioAdminForm formulario,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("usuarioId", id);
            prepararFormulario(authentication, model);

            return "admin/usuario-formulario";
        }

        try {
            usuarioService.actualizarDatosAdministrativos(id, formulario);

        } catch (IllegalArgumentException e) {

            if (e.getMessage().contains("correo")) {
                bindingResult.rejectValue(
                        "correo",
                        "usuario.correo.duplicado",
                        e.getMessage()
                );

                model.addAttribute("usuarioId", id);
                prepararFormulario(authentication, model);

                return "admin/usuario-formulario";
            }

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "Los datos del usuario se actualizaron correctamente."
        );

        return "redirect:/admin/usuarios";
    }

    // DATOS COMUNES DEL FORMULARIO
    private void prepararFormulario(
            Authentication authentication,
            Model model) {

        model.addAttribute("paginaAdmin", "usuarios");

        agregarAdministrador(model, authentication);
    }

    // DATOS COMUNES DEL LISTADO
    private void agregarDatosListado(
            Page<Usuario> paginaUsuarios,
            String busqueda,
            Authentication authentication,
            Model model) {

        model.addAttribute("nombreAdministrador",
                obtenerNombreAdministrador(authentication));

        model.addAttribute("paginaAdmin", "usuarios");
        model.addAttribute("busqueda", busqueda);

        model.addAttribute("paginaActual", paginaUsuarios.getNumber());
        model.addAttribute("totalPaginas", paginaUsuarios.getTotalPages());
        model.addAttribute("totalUsuarios", paginaUsuarios.getTotalElements());

        model.addAttribute("hayAnterior", paginaUsuarios.hasPrevious());
        model.addAttribute("haySiguiente", paginaUsuarios.hasNext());

        long desde = paginaUsuarios.getTotalElements() == 0
                ? 0
                : (long) paginaUsuarios.getNumber() * TAMANO_PAGINA + 1;

        long hasta = desde == 0
                ? 0
                : desde + paginaUsuarios.getNumberOfElements() - 1;

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
    }

    // OBTENER NOMBRE DEL ADMINISTRADOR
    private String obtenerNombreAdministrador(Authentication authentication) {

        return usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .map(Usuario::getNombreCompleto)
                .orElse("Administrador");
    }

    private void agregarAdministrador(
            Model model,
            Authentication authentication) {

        model.addAttribute(
                "nombreAdministrador",
                obtenerNombreAdministrador(authentication)
        );
    }
}