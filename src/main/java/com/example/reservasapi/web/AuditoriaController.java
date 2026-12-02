package com.example.reservasapi.web;

import com.example.reservasapi.domain.Auditoria;
import com.example.reservasapi.dto.Dtos.AuditoriaRequest;
import com.example.reservasapi.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @GetMapping
    public List<Auditoria> listar() {
        return auditoria.listar();
    }

    /** Para eventos que genera la app (Logout, Evidencia fotográfica). El servidor pone la fecha y hora. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Auditoria registrar(@Valid @RequestBody AuditoriaRequest req) {
        return auditoria.registrar(req.usuario(), req.accion(), req.detalle());
    }
}
