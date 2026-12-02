package com.example.reservasapi.repository;

import com.example.reservasapi.domain.Reserva;
import com.example.reservasapi.domain.TipoEspacio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, String> {

    List<Reserva> findBySolicitanteId(String solicitanteId);

    List<Reserva> findByEspacioAndFechaReserva(TipoEspacio espacio, String fechaReserva);
}
