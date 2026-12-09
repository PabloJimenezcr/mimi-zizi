package com.mimiyzizi.grooming.repository;

import com.mimiyzizi.grooming.domain.Usuario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Buscar un usuario por correo electrónico
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    // Verificar si un correo ya está registrado
    boolean existsByCorreoIgnoreCase(String correo);

    // Comprobar si otro usuario ya utiliza el correo
    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    // Buscar usuarios por nombre, correo o teléfono con paginación
    Page<Usuario> findByNombreCompletoContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrTelefonoContainingIgnoreCase(
            String nombre,
            String correo,
            String telefono,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT u
                FROM Usuario u
                WHERE u.id = :id
            """)
    Optional<Usuario> buscarPorIdConBloqueo(@Param("id") Long id);
}