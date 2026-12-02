package com.example.reservasapi.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    private String id;

    @Column(nullable = false)
    private String solicitanteId;

    @Column(nullable = false)
    private String solicitanteNombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEspacio espacio;

    @Column(length = 500)
    private String motivo;

    @Column(nullable = false, length = 10) // dd/MM/yyyy
    private String fechaReserva;

    @Column(nullable = false, length = 5) // HH:mm
    private String horaInicio;

    @Column(nullable = false, length = 5) // HH:mm
    private String horaFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReserva estado;

    @Column(nullable = false) // dd/MM/yyyy HH:mm
    private String fechaSolicitud;

    private String actividadEspecifica;

    private String cursoGrupo;

    private int cantidadParticipantes;

    @Column(length = 500)
    private String justificacionRechazo;

    @Column(nullable = false) // true = bloqueo institucional de Inspectoría
    private boolean bloqueo;

    public Reserva() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSolicitanteId() {
        return solicitanteId;
    }

    public void setSolicitanteId(String solicitanteId) {
        this.solicitanteId = solicitanteId;
    }

    public String getSolicitanteNombre() {
        return solicitanteNombre;
    }

    public void setSolicitanteNombre(String solicitanteNombre) {
        this.solicitanteNombre = solicitanteNombre;
    }

    public TipoEspacio getEspacio() {
        return espacio;
    }

    public void setEspacio(TipoEspacio espacio) {
        this.espacio = espacio;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getFechaReserva() {
        return fechaReserva;
    }

    public void setFechaReserva(String fechaReserva) {
        this.fechaReserva = fechaReserva;
    }

    public String getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(String horaInicio) {
        this.horaInicio = horaInicio;
    }

    public String getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(String horaFin) {
        this.horaFin = horaFin;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public void setEstado(EstadoReserva estado) {
        this.estado = estado;
    }

    public String getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(String fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public String getActividadEspecifica() {
        return actividadEspecifica;
    }

    public void setActividadEspecifica(String actividadEspecifica) {
        this.actividadEspecifica = actividadEspecifica;
    }

    public String getCursoGrupo() {
        return cursoGrupo;
    }

    public void setCursoGrupo(String cursoGrupo) {
        this.cursoGrupo = cursoGrupo;
    }

    public int getCantidadParticipantes() {
        return cantidadParticipantes;
    }

    public void setCantidadParticipantes(int cantidadParticipantes) {
        this.cantidadParticipantes = cantidadParticipantes;
    }

    public String getJustificacionRechazo() {
        return justificacionRechazo;
    }

    public void setJustificacionRechazo(String justificacionRechazo) {
        this.justificacionRechazo = justificacionRechazo;
    }

    public boolean isBloqueo() {
        return bloqueo;
    }

    public void setBloqueo(boolean bloqueo) {
        this.bloqueo = bloqueo;
    }

}
