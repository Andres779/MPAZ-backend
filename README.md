# MPAZ Reservas — API (Spring Boot)

Microservicio REST de la aplicación **MPAZ Reservas**, desarrollada para el **Colegio Marcela Paz**. Gestiona usuarios, espacios institucionales, reservas y el historial de auditoría, y guarda todo en **PostgreSQL (Neon)**.

La app Android que consume esta API está en su propio repositorio (ver [Proyecto completo](#proyecto-completo)).

---

## Qué hace

- **Autenticación** de usuarios con correo institucional (`@colegiomariapaz.cl`) y contraseña.
- **Reservas** de espacios, con las reglas de negocio validadas en el servidor.
- **Bloqueo de espacios** por parte de Inspectoría.
- **Catálogo de espacios** y gestión de su estado.
- **Gestión de usuarios** (crear y eliminar, solo Inspectoría).
- **Auditoría**: registro cronológico de las acciones del sistema.

### Reglas de negocio

| Regla | Detalle |
|---|---|
| **Anticipación** | Una reserva debe hacerse con al menos 24 horas de anticipación, calculadas con la hora de Chile (`America/Santiago`), no con la zona del servidor. |
| **Capacidad** | La cantidad de participantes no puede superar la capacidad máxima del espacio. |
| **Choques de horario** | No se acepta una reserva o bloqueo que se solape con otra reserva **Pendiente** o **Aprobada**, o con un bloqueo, del mismo espacio y fecha. Las reservas rechazadas, canceladas o finalizadas no bloquean el horario. |
| **Horario válido** | La hora de término debe ser posterior a la de inicio. Fecha en formato `dd/MM/yyyy` y horas en `HH:mm`. |
| **Estados de reserva** | Pendiente, Aprobada, Rechazada, Finalizada y Cancelada, con las transiciones de la tabla siguiente. |
| **Justificación** | Rechazar una reserva exige una justificación. Al cancelar es opcional. |
| **Permisos** | Inspectoría puede aplicar cualquier transición válida. El personal autorizado solo puede **cancelar sus propias reservas**. Crear usuarios, eliminarlos, bloquear espacios y cambiar el estado de un espacio son acciones exclusivas de Inspectoría. |
| **Usuarios** | El correo debe terminar en `@colegiomariapaz.cl` y no puede estar repetido. Un inspector no puede eliminarse a sí mismo y siempre debe quedar al menos un usuario de Inspectoría. |
| **Estados de espacio** | Disponible, Ocupado, En Mantenimiento o Fuera de Servicio. Si el estado no cambia, no se guarda ni se audita. |

**Transiciones de estado de una reserva**

| Estado actual | Puede pasar a |
|---|---|
| Pendiente | Aprobada, Rechazada, Cancelada |
| Aprobada | Finalizada, Cancelada |
| Rechazada / Finalizada / Cancelada | — (estados finales) |

---

## Tecnologías

- Java 21
- Spring Boot 4 (Spring Web MVC, Spring Data JPA, Bean Validation)
- PostgreSQL en [Neon](https://neon.tech)
- BCrypt (`spring-security-crypto`) para el hash de contraseñas
- Maven (con `mvnw`)
- Docker, y despliegue en [Render](https://render.com)

Herramientas de desarrollo: Visual Studio Code, Git y GitHub.

---

## Requisitos

- JDK 21
- Una base de datos PostgreSQL en Neon

## Variables de entorno

Los datos de conexión **nunca se suben a Git**: se leen de variables de entorno.

| Variable | Ejemplo |
|---|---|
| `NEON_URL` | `jdbc:postgresql://ep-xxxx.region.aws.neon.tech/neondb?sslmode=require` |
| `NEON_USER` | usuario de Neon |
| `NEON_PASSWORD` | contraseña de Neon |

## Ejecutar en local

Con las tres variables definidas:

```bash
./mvnw spring-boot:run        # Windows PowerShell: .\mvnw spring-boot:run
```

El servidor queda en `http://localhost:8080`. Desde el emulador de Android, el equipo anfitrión se ve como `http://10.0.2.2:8080`.

Al primer arranque, Hibernate crea las tablas y se siembran:
- **3 usuarios de prueba** (solo si la tabla `usuarios` está vacía), con contraseña `123456`.
- **Los 7 espacios** del colegio (los que falten).

| Correo | Rol |
|---|---|
| inspector@colegiomariapaz.cl | Inspectoría |
| juan@colegiomariapaz.cl | Personal Autorizado |
| ana@colegiomariapaz.cl | Personal Autorizado |

## Ejecutar con Docker

```bash
docker build -t mpaz-backend .
docker run -p 8080:8080 \
  -e NEON_URL="jdbc:postgresql://..." \
  -e NEON_USER="..." \
  -e NEON_PASSWORD="..." \
  mpaz-backend
```

El `Dockerfile` usa un build en dos etapas (Maven con JDK 21 para compilar y una imagen JRE 21 liviana para ejecutar) y expone el puerto 8080.

## Despliegue

El servicio está desplegado en **Render** a partir del `Dockerfile`, con las tres variables de entorno configuradas en el panel del servicio. Producción: `https://mpaz-backend-z8hd.onrender.com/`

> Render y Neon, en sus planes gratuitos, se "duermen" por inactividad: la primera petición después de un rato puede tardar más de un minuto en responder.

---

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Inicia sesión y devuelve el usuario (sin contraseña) |
| GET | `/api/usuarios` | Lista usuarios |
| POST | `/api/usuarios` | Crea un usuario (solo Inspectoría) |
| DELETE | `/api/usuarios/{id}?actorId=` | Elimina un usuario (solo Inspectoría) |
| GET | `/api/espacios` | Lista los espacios con su estado |
| PATCH | `/api/espacios/{tipo}/estado` | Cambia el estado de un espacio (solo Inspectoría); registra el estado anterior en la auditoría |
| GET | `/api/reservas?solicitanteId=` | Lista reservas (todas, o las de un solicitante) |
| POST | `/api/reservas` | Crea una reserva (valida capacidad, 24 h y choques de horario) |
| PATCH | `/api/reservas/{id}/estado` | Cambia el estado según las transiciones permitidas |
| POST | `/api/reservas/bloqueos` | Bloquea un espacio en una fecha y horario (solo Inspectoría) |
| GET | `/api/auditoria` | Historial, del más reciente al más antiguo |
| POST | `/api/auditoria` | Registra un evento enviado por la app (Logout, Evidencia fotográfica) |

Valores de `tipo` de espacio: `LABORATORIO`, `LABORATORIO_CIENCIAS`, `BIBLIOTECA`, `SALA_SENSORIAL`, `CIEMP`, `SALA_REUNIONES`, `HUERTO`.

### Ejemplos

Iniciar sesión:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"inspector@colegiomariapaz.cl","contrasenia":"123456"}'
```

Crear una reserva (`solicitanteId` es el `id` que devuelve el login):

```bash
curl -X POST http://localhost:8080/api/reservas \
  -H "Content-Type: application/json" \
  -d '{
    "solicitanteId": "2",
    "espacio": "LABORATORIO",
    "motivo": "Clase de programación",
    "fechaReserva": "10/12/2026",
    "horaInicio": "09:00",
    "horaFin": "09:45",
    "actividadEspecifica": "Introducción a Scratch",
    "cursoGrupo": "5° Básico A",
    "cantidadParticipantes": 25
  }'
```

Aprobar una reserva como Inspectoría:

```bash
curl -X PATCH http://localhost:8080/api/reservas/RES-1234/estado \
  -H "Content-Type: application/json" \
  -d '{"actorId":"1","nuevoEstado":"APROBADA"}'
```

Listar espacios:

```bash
curl http://localhost:8080/api/espacios
```

### Errores

Todas las respuestas de error tienen la misma forma, para que la app pueda mostrar el mensaje tal cual:

```json
{ "mensaje": "Las reservas deben realizarse con al menos 24 horas de anticipación." }
```

| Código | Cuándo ocurre |
|---|---|
| 400 | Datos inválidos: campos vacíos, formato de fecha u hora, capacidad superada, menos de 24 h, falta la justificación al rechazar |
| 401 | Credenciales incorrectas |
| 403 | El usuario no tiene permisos para la acción |
| 404 | Usuario, reserva o espacio no encontrado |
| 409 | Conflicto: choque de horario, transición de estado no permitida, correo repetido |

---

## Modelo de datos

| Tabla | Contenido |
|---|---|
| `usuarios` | `id`, `nombre`, `correo`, `contrasenia` (hash BCrypt), `rol` (`INSPECTORIA` o `AUTORIZADO`) |
| `espacios` | `tipo` (clave), `nombre`, `descripcion`, `ubicacion`, `capacidad`, `estado` |
| `reservas` | `id` (`RES-xxxx` o `BLOQUEO-xxxx`), solicitante, `espacio`, `motivo`, `fecha_reserva`, `hora_inicio`, `hora_fin`, `estado`, `fecha_solicitud`, `actividad_especifica`, `curso_grupo`, `cantidad_participantes`, `justificacion_rechazo`, `bloqueo` |
| `auditoria` | `id`, `fecha_hora`, `usuario`, `accion`, `detalle` |

**Bloqueos:** se guardan en la tabla `reservas` con `bloqueo = true`, id `BLOQUEO-xxxx`, estado Rechazada y el solicitante marcado como `[BLOQUEO INSTITUCIONAL]`, de modo que ocupan el horario sin ser una solicitud real.

**Auditoría:** el servidor registra Login, Reserva Creada, Actualización de estado, Usuario Creado, Usuario Eliminado, Cambio de Estado de Espacio y Bloqueo de Espacio. Solo Logout y Evidencia Fotográfica los envía la app, a través de `POST /api/auditoria`.

---

## Estructura del proyecto

```
src/main/java/com/example/reservasapi
├── config/       Reloj con zona horaria, BCrypt y datos iniciales (DataInitializer)
├── domain/       Entidades JPA y enums (Usuario, Espacio, Reserva, Auditoria)
├── repository/   Interfaces Spring Data JPA
├── dto/          Cuerpos de petición y respuesta, con validación
├── service/      Reglas de negocio (capacidad, 24 h, choques, transiciones, permisos)
└── web/          Controladores REST y manejo global de errores
```

---

## Limitaciones conocidas

- **No hay tokens de sesión (JWT).** El login valida las credenciales, pero las acciones posteriores identifican al usuario por el `actorId` / `solicitanteId` enviado en la petición, y los permisos se validan contra el rol de ese usuario. Es suficiente para un proyecto académico; para producción real convendría agregar autenticación con tokens.
- **`spring.jpa.hibernate.ddl-auto=update`** crea y actualiza las tablas automáticamente; está pensado para desarrollo.
- **`POST /api/auditoria`** acepta eventos desde la app sin verificar al usuario indicado.
- Fechas y horas se almacenan como texto (`dd/MM/yyyy`, `HH:mm`), el mismo formato que usa la app.

---

## Proyecto completo

| Parte | Repositorio |
|---|---|
| App Android (Kotlin + Jetpack Compose) | repositorio de la app MPAZ Reservas |
| Backend (este repositorio) | [Andres779/MPAZ-backend](https://github.com/Andres779/MPAZ-backend) |
