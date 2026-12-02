package com.example.reservasapi.service;

import com.example.reservasapi.domain.Auditoria;
import com.example.reservasapi.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AuditoriaService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AuditoriaRepository repo;
    private final Clock clock;

    public AuditoriaService(AuditoriaRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    public Auditoria registrar(String usuario, String accion, String detalle) {
        Auditoria evento = new Auditoria();
        evento.setFechaHora(LocalDateTime.now(clock).format(FORMATO));
        evento.setUsuario(usuario);
        evento.setAccion(accion);
        evento.setDetalle(detalle);
        return repo.save(evento);
    }

    public List<Auditoria> listar() {
        return repo.findAllByOrderByIdDesc();
    }
}
