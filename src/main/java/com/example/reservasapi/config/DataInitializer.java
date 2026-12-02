package com.example.reservasapi.config;

import com.example.reservasapi.domain.Espacio;
import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.TipoEspacio;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.repository.EspacioRepository;
import com.example.reservasapi.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Siembra inicial: usuarios de prueba y los 7 espacios (solo si faltan). */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final EspacioRepository espacios;
    private final PasswordEncoder encoder;

    public DataInitializer(UsuarioRepository usuarios, EspacioRepository espacios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.espacios = espacios;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() == 0) {
            String hash = encoder.encode("123456");
            usuarios.save(new Usuario("1", "Inspector General", "inspector@colegiomariapaz.cl", hash, RolUsuario.INSPECTORIA));
            usuarios.save(new Usuario("2", "Profe Juan", "juan@colegiomariapaz.cl", hash, RolUsuario.AUTORIZADO));
            usuarios.save(new Usuario("3", "Profe Ana", "ana@colegiomariapaz.cl", hash, RolUsuario.AUTORIZADO));
        }

        sembrarEspacio(TipoEspacio.LABORATORIO,
                "Laboratorio de Computación equipado con 30 PCs, proyector y pizarra inteligente.", "Pabellón A, Piso 2");
        sembrarEspacio(TipoEspacio.LABORATORIO_CIENCIAS,
                "Laboratorio de Ciencias equipado para experiencias científicas y experimentación escolar.", "Pabellón B, Piso 2");
        sembrarEspacio(TipoEspacio.BIBLIOTECA,
                "Espacio de lectura silenciosa con mesas de trabajo grupal y colecciones bibliográficas.", "Pabellón B, Piso 1");
        sembrarEspacio(TipoEspacio.SALA_SENSORIAL,
                "Sala acondicionada con estímulos controlados para apoyo pedagógico y bienestar.", "Pabellón C, Piso 1");
        sembrarEspacio(TipoEspacio.CIEMP,
                "Centro de Innovación Educativa Marcela Paz con tecnología y herramientas digitales avanzadas.", "Edificio Central, Piso 2");
        sembrarEspacio(TipoEspacio.SALA_REUNIONES,
                "Sala insonorizada ideal para reuniones de apoderados, UTP o consejo de profesores.", "Edificio Administrativo, Piso 1");
        sembrarEspacio(TipoEspacio.HUERTO,
                "Huerto escolar al aire libre para actividades de ciencias naturales y educación ambiental.", "Zona Exterior / Patio Trasero");
    }

    private void sembrarEspacio(TipoEspacio tipo, String descripcion, String ubicacion) {
        if (!espacios.existsById(tipo.name())) {
            espacios.save(new Espacio(tipo.name(), tipo.getDisplayName(), descripcion, ubicacion,
                    tipo.getCapacidadMaxima(), "Disponible"));
        }
    }
}
