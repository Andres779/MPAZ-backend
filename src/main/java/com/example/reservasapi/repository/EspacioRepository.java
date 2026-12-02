package com.example.reservasapi.repository;

import com.example.reservasapi.domain.Espacio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EspacioRepository extends JpaRepository<Espacio, String> {
}
