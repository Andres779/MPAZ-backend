package com.example.reservasapi.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "espacios")
public class Espacio {

    @Id @Column(length = 40) // nombre del enum TipoEspacio, p. ej. BIBLIOTECA
    private String tipo;

    @Column(nullable = false)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    private String ubicacion;

    private int capacidad;

    @Column(nullable = false) // Disponible, Ocupado, En Mantenimiento, Fuera de Servicio
    private String estado;

    public Espacio() {
    }

    public Espacio(String tipo, String nombre, String descripcion, String ubicacion, int capacidad, String estado) {
        this.tipo = tipo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.ubicacion = ubicacion;
        this.capacidad = capacidad;
        this.estado = estado;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

}
