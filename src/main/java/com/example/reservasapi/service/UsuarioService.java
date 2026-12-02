package com.example.reservasapi.service;

import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.CrearUsuarioRequest;
import com.example.reservasapi.dto.Dtos.LoginRequest;
import com.example.reservasapi.dto.Dtos.UsuarioResponse;
import com.example.reservasapi.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UsuarioService {

    private static final String DOMINIO = "@colegiomariapaz.cl";

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final AuditoriaService auditoria;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder, AuditoriaService auditoria) {
        this.repo = repo;
        this.encoder = encoder;
        this.auditoria = auditoria;
    }

    public UsuarioResponse autenticar(LoginRequest req) {
        Usuario usuario = repo.findByCorreoIgnoreCase(req.correo().trim())
                .filter(u -> encoder.matches(req.contrasenia(), u.getContrasenia()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas"));
        auditoria.registrar(usuario.getNombre(), "Login", "Usuario " + usuario.getNombre() + " inició sesión");
        return UsuarioResponse.de(usuario);
    }

    public List<UsuarioResponse> listar() {
        return repo.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest req) {
        Usuario actor = exigirInspectoria(req.actorId());
        String correo = req.correo().trim().toLowerCase();

        if (!correo.endsWith(DOMINIO)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El correo debe ser institucional (" + DOMINIO + ")");
        }
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }

        Usuario nuevo = new Usuario(UUID.randomUUID().toString(), req.nombre().trim(), correo,
                encoder.encode(req.contrasenia()), req.rol());
        repo.save(nuevo);
        auditoria.registrar(actor.getNombre(), "Usuario Creado",
                "Inspectoría creó a " + nuevo.getNombre() + " (" + nuevo.getRol().getDisplayName() + ")");
        return UsuarioResponse.de(nuevo);
    }

    @Transactional
    public void eliminar(String actorId, String idUsuario) {
        Usuario actor = exigirInspectoria(actorId);
        Usuario objetivo = obtener(idUsuario);

        if (objetivo.getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes eliminar tu propio usuario.");
        }
        if (objetivo.getRol() == RolUsuario.INSPECTORIA && repo.countByRol(RolUsuario.INSPECTORIA) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Debe existir al menos un usuario de Inspectoría.");
        }

        repo.delete(objetivo);
        auditoria.registrar(actor.getNombre(), "Usuario Eliminado", "Se eliminó al usuario: " + objetivo.getNombre());
    }

    public Usuario obtener(String id) {
        return repo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado: " + id));
    }

    /** Verifica que quien ejecuta la acción sea de Inspectoría. */
    public Usuario exigirInspectoria(String actorId) {
        Usuario actor = obtener(actorId);
        if (actor.getRol() != RolUsuario.INSPECTORIA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo Inspectoría puede realizar esta acción.");
        }
        return actor;
    }
}
