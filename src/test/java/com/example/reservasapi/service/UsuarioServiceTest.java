package com.example.reservasapi.service;

import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.CrearUsuarioRequest;
import com.example.reservasapi.dto.Dtos.LoginRequest;
import com.example.reservasapi.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de negocio de usuarios: acceso, correo institucional, unicidad, contraseñas y eliminación. */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock private UsuarioRepository repo;
    @Mock private AuditoriaService auditoria;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService service;
    private Usuario inspector;
    private Usuario otroInspector;
    private Usuario autorizado;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(repo, encoder, auditoria);
        inspector = new Usuario("u1", "Inspector General", "inspector@colegiomariapaz.cl", encoder.encode("123456"), RolUsuario.INSPECTORIA);
        otroInspector = new Usuario("u2", "Otro Inspector", "otro@colegiomariapaz.cl", encoder.encode("123456"), RolUsuario.INSPECTORIA);
        autorizado = new Usuario("u3", "Juan", "juan@colegiomariapaz.cl", encoder.encode("123456"), RolUsuario.AUTORIZADO);
    }

    /** Regla: la contraseña debe coincidir con el hash guardado para iniciar sesión. */
    @Test
    void loginConContraseniaIncorrectaEsRechazado() {
        when(repo.findByCorreoIgnoreCase("juan@colegiomariapaz.cl")).thenReturn(Optional.of(autorizado));
        LoginRequest req = new LoginRequest("juan@colegiomariapaz.cl", "clave-mala");

        ApiException ex = assertThrows(ApiException.class, () -> service.autenticar(req));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        verify(auditoria, never()).registrar(any(), any(), any());
    }

    /** Regla: solo Inspectoría puede crear usuarios. */
    @Test
    void personalAutorizadoNoPuedeCrearUsuarios() {
        when(repo.findById("u3")).thenReturn(Optional.of(autorizado));
        CrearUsuarioRequest req = new CrearUsuarioRequest("u3", "Ana", "ana@colegiomariapaz.cl", "123456", RolUsuario.AUTORIZADO);

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(repo, never()).save(any());
    }

    /** Regla: el correo debe ser institucional (@colegiomariapaz.cl). */
    @Test
    void rechazaUnCorreoQueNoEsInstitucional() {
        when(repo.findById("u1")).thenReturn(Optional.of(inspector));
        CrearUsuarioRequest req = new CrearUsuarioRequest("u1", "Ana", "ana@gmail.com", "123456", RolUsuario.AUTORIZADO);

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    /** Regla: no pueden existir dos usuarios con el mismo correo (sin distinguir mayúsculas). */
    @Test
    void rechazaUnCorreoYaRegistrado() {
        when(repo.findById("u1")).thenReturn(Optional.of(inspector));
        when(repo.existsByCorreoIgnoreCase("ana@colegiomariapaz.cl")).thenReturn(true);
        CrearUsuarioRequest req = new CrearUsuarioRequest("u1", "Ana", "Ana@ColegioMariaPaz.cl", "123456", RolUsuario.AUTORIZADO);

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    /** Regla: la contraseña se guarda como hash BCrypt, nunca en texto plano. */
    @Test
    void laContraseniaSeGuardaComoHashNuncaEnTextoPlano() {
        when(repo.findById("u1")).thenReturn(Optional.of(inspector));
        CrearUsuarioRequest req = new CrearUsuarioRequest("u1", "Ana", "ana@colegiomariapaz.cl", "123456", RolUsuario.AUTORIZADO);

        service.crear(req);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(captor.capture());
        String guardada = captor.getValue().getContrasenia();
        assertNotEquals("123456", guardada);
        assertTrue(encoder.matches("123456", guardada));
    }

    /** Regla: un usuario de Inspectoría no puede eliminarse a sí mismo. */
    @Test
    void noPuedeEliminarseASiMismo() {
        when(repo.findById("u1")).thenReturn(Optional.of(inspector));

        ApiException ex = assertThrows(ApiException.class, () -> service.eliminar("u1", "u1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(repo, never()).delete(any());
    }

    /** Regla: debe existir siempre al menos un usuario de Inspectoría. */
    @Test
    void noPuedeEliminarseElUltimoUsuarioDeInspectoria() {
        when(repo.findById("u1")).thenReturn(Optional.of(inspector));
        when(repo.findById("u2")).thenReturn(Optional.of(otroInspector));
        when(repo.countByRol(RolUsuario.INSPECTORIA)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> service.eliminar("u1", "u2"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(repo, never()).delete(any());
    }
}
