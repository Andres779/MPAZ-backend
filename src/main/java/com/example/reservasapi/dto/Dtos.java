package com.example.reservasapi.dto;

import com.example.reservasapi.domain.EstadoReserva;
import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.TipoEspacio;
import com.example.reservasapi.domain.Usuario;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Cuerpos de las peticiones y respuestas de la API (records inmutables con validación). */
public final class Dtos {

    private Dtos() {
    }

    // ---- Auth / usuarios ----
    public record LoginRequest(
            @NotBlank String correo,
            @NotBlank String contrasenia) {
    }

    /** Nunca incluye la contraseña. */
    public record UsuarioResponse(String id, String nombre, String correo, RolUsuario rol) {
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
        }
    }

    public record CrearUsuarioRequest(
            @NotBlank String actorId,
            @NotBlank String nombre,
            @NotBlank String correo,
            @NotBlank String contrasenia,
            @NotNull RolUsuario rol) {
    }

    // ---- Espacios ----
    public record CambiarEstadoEspacioRequest(
            @NotBlank String actorId,
            @NotBlank String estado) {
    }

    // ---- Reservas ----
    public record CrearReservaRequest(
            @NotBlank String solicitanteId,
            @NotNull TipoEspacio espacio,
            @NotBlank String motivo,
            @NotBlank @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "debe tener formato dd/MM/yyyy") String fechaReserva,
            @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}", message = "debe tener formato HH:mm") String horaInicio,
            @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}", message = "debe tener formato HH:mm") String horaFin,
            @NotBlank String actividadEspecifica,
            @NotBlank String cursoGrupo,
            @Min(value = 1, message = "debe ser al menos 1") int cantidadParticipantes) {
    }

    public record CambiarEstadoReservaRequest(
            @NotBlank String actorId,
            @NotNull EstadoReserva nuevoEstado,
            String justificacion) {
    }

    public record BloqueoRequest(
            @NotBlank String actorId,
            @NotNull TipoEspacio espacio,
            @NotBlank @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "debe tener formato dd/MM/yyyy") String fechaReserva,
            @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}", message = "debe tener formato HH:mm") String horaInicio,
            @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}", message = "debe tener formato HH:mm") String horaFin,
            @NotBlank String motivo) {
    }

    // ---- Auditoría ----
    public record AuditoriaRequest(
            @NotBlank String usuario,
            @NotBlank String accion,
            @NotBlank String detalle) {
    }
}
