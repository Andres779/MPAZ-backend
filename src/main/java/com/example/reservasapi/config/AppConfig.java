package com.example.reservasapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    /** Hash de contraseñas con BCrypt (solo la librería de cifrado, sin Spring Security completo). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Reloj con la zona horaria del colegio. Así la regla de "24 horas de anticipación"
     * no depende de la zona del servidor, y es fácil de controlar en pruebas unitarias.
     */
    @Bean
    public Clock clock(@Value("${app.zona-horaria:America/Santiago}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
