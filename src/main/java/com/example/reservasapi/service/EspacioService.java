package com.example.reservasapi.service;

import com.example.reservasapi.domain.Espacio;
import com.example.reservasapi.domain.TipoEspacio;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.CambiarEstadoEspacioRequest;
import com.example.reservasapi.repository.EspacioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class EspacioService {

    public static final Set<String> ESTADOS_VALIDOS =
            Set.of("Disponible", "Ocupado", "En Mantenimiento", "Fuera de Servicio");

    private final EspacioRepository repo;
    private final UsuarioService usuarios;
    private final AuditoriaService auditoria;

    public EspacioService(EspacioRepository repo, UsuarioService usuarios, AuditoriaService auditoria) {
        this.repo = repo;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
    }

    public List<Espacio> listar() {
        // Mismo orden que el enum TipoEspacio (el de la app)
        return repo.findAll().stream()
                .sorted(Comparator.comparingInt(e -> TipoEspacio.valueOf(e.getTipo()).ordinal()))
                .toList();
    }

    @Transactional
    public Espacio cambiarEstado(String tipo, CambiarEstadoEspacioRequest req) {
        Usuario actor = usuarios.exigirInspectoria(req.actorId());

        if (!ESTADOS_VALIDOS.contains(req.estado())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Estado inválido. Valores permitidos: " + String.join(", ", ESTADOS_VALIDOS));
        }
        Espacio espacio = repo.findById(tipo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Espacio no encontrado: " + tipo));

        String anterior = espacio.getEstado();
        if (anterior.equals(req.estado())) {
            return espacio; // sin cambio real: no se guarda ni se audita
        }

        espacio.setEstado(req.estado());
        repo.save(espacio);

        // Formato que lee HistorialScreen: "El recinto 'X' cambió del estado 'A' a 'B'"
        auditoria.registrar(actor.getNombre(), "Cambio de Estado de Espacio",
                "El recinto '" + espacio.getNombre() + "' cambió del estado '" + anterior + "' a '" + req.estado() + "'");
        return espacio;
    }
}
