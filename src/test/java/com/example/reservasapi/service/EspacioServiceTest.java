package com.example.reservasapi.service;

import com.example.reservasapi.domain.Espacio;
import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.CambiarEstadoEspacioRequest;
import com.example.reservasapi.repository.EspacioRepository;
import com.example.reservasapi.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de negocio sobre el estado de los espacios. */
@ExtendWith(MockitoExtension.class)
class EspacioServiceTest {

    @Mock private EspacioRepository espacioRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private AuditoriaService auditoria;

    private EspacioService service;
    private Usuario inspector;
    private Usuario autorizado;

    @BeforeEach
    void setUp() {
        UsuarioService usuarios = new UsuarioService(usuarioRepo, new BCryptPasswordEncoder(), auditoria);
        service = new EspacioService(espacioRepo, usuarios, auditoria);
        inspector = new Usuario("u2", "Inspector General", "inspector@colegiomariapaz.cl", "hash", RolUsuario.INSPECTORIA);
        autorizado = new Usuario("u1", "Juan", "juan@colegiomariapaz.cl", "hash", RolUsuario.AUTORIZADO);
    }

    /** Regla: solo Inspectoría puede cambiar el estado de un espacio. */
    @Test
    void soloInspectoriaPuedeCambiarElEstadoDeUnEspacio() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        CambiarEstadoEspacioRequest req = new CambiarEstadoEspacioRequest("u1", "Ocupado");

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarEstado("BIBLIOTECA", req));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(espacioRepo, never()).save(any());
    }

    /** Regla: el estado solo puede ser Disponible, Ocupado, En Mantenimiento o Fuera de Servicio. */
    @Test
    void rechazaUnEstadoQueNoEstaEntreLosValidos() {
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        CambiarEstadoEspacioRequest req = new CambiarEstadoEspacioRequest("u2", "Cerrado");

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarEstado("BIBLIOTECA", req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    /** Regla: si el estado no cambia, no se guarda ni se registra en la auditoría. */
    @Test
    void noGuardaNiAuditaSiElEstadoNoCambia() {
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        Espacio biblioteca = new Espacio("BIBLIOTECA", "Biblioteca", "Lectura silenciosa", "Pabellón B", 40, "Disponible");
        when(espacioRepo.findById("BIBLIOTECA")).thenReturn(Optional.of(biblioteca));

        service.cambiarEstado("BIBLIOTECA", new CambiarEstadoEspacioRequest("u2", "Disponible"));

        verify(espacioRepo, never()).save(any());
        verify(auditoria, never()).registrar(any(), any(), any());
    }
}
