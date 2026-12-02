package com.example.reservasapi.repository;

import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByRol(RolUsuario rol);
}
