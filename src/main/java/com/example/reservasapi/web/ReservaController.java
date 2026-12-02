package com.example.reservasapi.web;

import com.example.reservasapi.domain.Reserva;
import com.example.reservasapi.dto.Dtos.BloqueoRequest;
import com.example.reservasapi.dto.Dtos.CambiarEstadoReservaRequest;
import com.example.reservasapi.dto.Dtos.CrearReservaRequest;
import com.example.reservasapi.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    /** GET /api/reservas?solicitanteId=2  (sin parámetro devuelve todas) */
    @GetMapping
    public List<Reserva> listar(@RequestParam(required = false) String solicitanteId) {
        return reservas.listar(solicitanteId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reserva crear(@Valid @RequestBody CrearReservaRequest req) {
        return reservas.crear(req);
    }

    @PatchMapping("/{id}/estado")
    public Reserva cambiarEstado(@PathVariable String id, @Valid @RequestBody CambiarEstadoReservaRequest req) {
        return reservas.cambiarEstado(id, req);
    }

    @PostMapping("/bloqueos")
    @ResponseStatus(HttpStatus.CREATED)
    public Reserva bloquear(@Valid @RequestBody BloqueoRequest req) {
        return reservas.bloquear(req);
    }
}
