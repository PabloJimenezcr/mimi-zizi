package com.mimiyzizi.grooming.service;

import com.mimiyzizi.grooming.domain.RolUsuario;
import com.mimiyzizi.grooming.domain.Usuario;
import com.mimiyzizi.grooming.dto.RegistroForm;
import com.mimiyzizi.grooming.dto.UsuarioAdminForm;
import com.mimiyzizi.grooming.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean correoRegistrado(String correo) {
        return correo != null && usuarioRepository.existsByCorreoIgnoreCase(correo.trim());
    }

    @Transactional
    public Usuario registrarCliente(RegistroForm formulario) {
        String correo = formulario.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new IllegalArgumentException("Este correo ya tiene una cuenta. Puedes iniciar sesión.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(formulario.getNombreCompleto().trim());
        usuario.setTelefono(formulario.getTelefono().trim());
        usuario.setCorreo(correo);
        usuario.setContrasena(passwordEncoder.encode(formulario.getContrasena()));
        usuario.setRol(RolUsuario.CLIENTE);
        usuario.setActivo(true);
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioAdminForm obtenerFormularioAdministracion(Long id) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el usuario solicitado."));

        UsuarioAdminForm formulario = new UsuarioAdminForm();

        formulario.setNombreCompleto(usuario.getNombreCompleto());
        formulario.setCorreo(usuario.getCorreo());
        formulario.setTelefono(usuario.getTelefono());

        return formulario;
    }

    @Transactional
    public void actualizarDatosAdministrativos(
            Long id,
            UsuarioAdminForm formulario) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el usuario solicitado."));

        String correo = formulario.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new IllegalArgumentException(
                    "Este correo ya está registrado por otro usuario.");
        }

        usuario.setNombreCompleto(formulario.getNombreCompleto().trim());
        usuario.setCorreo(correo);
        usuario.setTelefono(formulario.getTelefono().trim());

        usuarioRepository.save(usuario);
    }

}
