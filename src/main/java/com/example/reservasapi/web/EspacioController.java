package com.example.reservasapi.web;

import com.example.reservasapi.domain.Espacio;
import com.example.reservasapi.dto.Dtos.CambiarEstadoEspacioRequest;
import com.example.reservasapi.service.EspacioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/espacios")
public class EspacioController {

    private final EspacioService espacios;

    public EspacioController(EspacioService espacios) {
        this.espacios = espacios;
    }

    @GetMapping
    public List<Espacio> listar() {
        return espacios.listar();
    }

    @PatchMapping("/{tipo}/estado")
    public Espacio cambiarEstado(@PathVariable String tipo, @Valid @RequestBody CambiarEstadoEspacioRequest req) {
        return espacios.cambiarEstado(tipo, req);
    }
}
