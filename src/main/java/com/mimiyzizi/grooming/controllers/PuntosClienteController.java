package com.mimiyzizi.grooming.controllers;

import com.mimiyzizi.grooming.domain.Usuario;
import com.mimiyzizi.grooming.dto.ResumenPuntosClienteDTO;
import com.mimiyzizi.grooming.repository.UsuarioRepository;
import com.mimiyzizi.grooming.service.PuntosService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/cliente/puntos")
public class PuntosClienteController {

    private final UsuarioRepository usuarioRepository;
    private final PuntosService puntosService;

    public PuntosClienteController(
            UsuarioRepository usuarioRepository,
            PuntosService puntosService) {

        this.usuarioRepository = usuarioRepository;
        this.puntosService = puntosService;
    }

    @GetMapping
    public String consultarMisPuntos(
            Authentication authentication,
            Model model) {

        Usuario cliente = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró la cuenta del cliente."));

        ResumenPuntosClienteDTO resumen = puntosService.obtenerResumenMovimientos(cliente.getId());

        model.addAttribute("usuario", cliente);
        model.addAttribute("resumenPuntos", resumen);
        model.addAttribute("paginaCliente", "puntos");

        return "cliente/puntos";
    }
}