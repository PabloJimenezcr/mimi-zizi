package com.mimiyzizi.grooming.controllers;

import com.mimiyzizi.grooming.dto.CitaClienteDTO;
import com.mimiyzizi.grooming.service.CitaService;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/cliente/citas")
public class CitaClienteController {

    private final CitaService citaService;

    public CitaClienteController(CitaService citaService) {
        this.citaService = citaService;
    }

    @GetMapping
    public String listarMisCitas(
            Authentication authentication,
            Model model) {

        List<CitaClienteDTO> citas =
                citaService.listarCitasCliente(authentication.getName());

        model.addAttribute("citas", citas);
        model.addAttribute("totalCitas", citas.size());
        model.addAttribute("paginaCliente", "citas");

        return "cliente/citas/listado";
    }
}