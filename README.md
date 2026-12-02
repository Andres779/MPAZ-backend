# MPAZ Reservas — API (Spring Boot)

Microservicio REST de la app **MPAZ Reservas**. Guarda usuarios, espacios, reservas y auditoría en **PostgreSQL (Neon)**.

## Requisitos
- JDK 21
- Una base de datos Neon (PostgreSQL)

## Variables de entorno (nunca se suben a Git)
| Variable | Ejemplo |
|---|---|
| `NEON_URL` | `jdbc:postgresql://ep-xxxx.region.aws.neon.tech/neondb?sslmode=require` |
| `NEON_USER` | usuario de Neon |
| `NEON_PASSWORD` | contraseña de Neon |

## Ejecutar
```
./mvnw spring-boot:run        # Windows PowerShell: .\mvnw spring-boot:run
```
Servidor en `http://localhost:8080`. Desde el emulador de Android: `http://10.0.2.2:8080`.
Al primer arranque se crean las tablas y se siembran 3 usuarios (clave `123456`) y los 7 espacios.

## Endpoints
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Inicia sesión |
| GET / POST | `/api/usuarios` | Lista / crea usuarios (crear: solo Inspectoría) |
| DELETE | `/api/usuarios/{id}?actorId=` | Elimina usuario (solo Inspectoría) |
| GET | `/api/espacios` | Lista espacios con su estado |
| PATCH | `/api/espacios/{tipo}/estado` | Cambia el estado (solo Inspectoría); registra el estado anterior en la auditoría |
| GET | `/api/reservas?solicitanteId=` | Lista reservas (todas o de un solicitante) |
| POST | `/api/reservas` | Crea una reserva (valida capacidad, 24 h y choques de horario) |
| PATCH | `/api/reservas/{id}/estado` | Cambia el estado según las transiciones permitidas |
| POST | `/api/reservas/bloqueos` | Bloquea un espacio (solo Inspectoría) |
| GET / POST | `/api/auditoria` | Historial / registra eventos de la app (Logout, Evidencia) |

Los errores devuelven `{"mensaje": "..."}` con el código HTTP correspondiente (400, 401, 403, 404, 409).

## Prueba rápida
```
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"correo":"inspector@colegiomariapaz.cl","contrasenia":"123456"}'
curl http://localhost:8080/api/espacios
```

## Estructura
```
config/      Reloj con zona horaria, BCrypt y datos iniciales
domain/      Entidades JPA y enums (Usuario, Espacio, Reserva, Auditoria)
repository/  Interfaces Spring Data JPA
dto/         Cuerpos de petición/respuesta con validación
service/     Reglas de negocio (capacidad, 24 h, choques, transiciones, permisos)
web/         Controladores REST y manejo de errores
```
