package com.example.reservasapi.repository;

import com.example.reservasapi.domain.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    /** Más recientes primero. */
    List<Auditoria> findAllByOrderByIdDesc();
}
