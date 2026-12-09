package com.mimiyzizi.grooming.controllers;

import com.mimiyzizi.grooming.repository.UsuarioRepository;
import com.mimiyzizi.grooming.service.PuntosService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PanelController {

    private static final int META_CANJE = 50;

    private final UsuarioRepository usuarioRepository;
    private final PuntosService puntosService;

    public PanelController(
            UsuarioRepository usuarioRepository,
            PuntosService puntosService) {

        this.usuarioRepository = usuarioRepository;
        this.puntosService = puntosService;
    }

    @GetMapping("/cliente/inicio")
    public String inicioCliente(
            Authentication authentication,
            Model model) {

        model.addAttribute("saldoPuntos", 0L);
        model.addAttribute("progresoPuntos", 0);
        model.addAttribute("puntosFaltantes", META_CANJE);

        usuarioRepository.findByCorreoIgnoreCase(authentication.getName())
                .ifPresent(usuario -> {
                    model.addAttribute("usuario", usuario);

                    long saldo = puntosService.obtenerSaldo(usuario.getId());
                    int progreso = (int) Math.min(100L, saldo * 100L / META_CANJE);
                    long faltantes = Math.max(0L, META_CANJE - saldo);

                    model.addAttribute("saldoPuntos", saldo);
                    model.addAttribute("progresoPuntos", progreso);
                    model.addAttribute("puntosFaltantes", faltantes);
                });

        return "cliente/inicio";
    }

    @GetMapping("/admin/inicio")
    public String inicioAdmin(
            Authentication authentication,
            Model model) {

        model.addAttribute("paginaAdmin", "inicio");

        String nombreAdministrador = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .map(usuario -> usuario.getNombreCompleto())
                .orElse("Administrador");

        model.addAttribute("nombreAdministrador", nombreAdministrador);

        return "admin/inicio";
    }
}
