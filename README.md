# EducaPro — Examen Final Transversal (DSY1104 Fullstack II)

Plataforma de gestión de cursos de EducaPro: React (frontend) + Spring Boot (**12 microservicios**) + MySQL,
con un **API Gateway** como único punto de entrada que **anonimiza los endpoints**.

## Arquitectura

```
                                     ┌─► ms-auth           (8081)  inicio de sesión y token JWT
                                     ├─► ms-usuarios       (8082)  CRUD de usuarios y roles
                                     ├─► ms-cursos         (8083)  catálogo de cursos (CRUD)
                                     ├─► ms-docentes       (8084)  carga académica y asignación de profesores
React (5173) ─► api-gateway (8080) ──┼─► ms-matriculas    (8085)  venta de cursos (matrícula) y cupos
               códigos C001…C110     ├─► ms-pagos          (8086)  tarjeta, crédito en cuotas, efectivo
                                     ├─► ms-devoluciones   (8087)  anulación y reembolso
                                     ├─► ms-calificaciones (8088)  notas y promedio
                                     ├─► ms-asistencia     (8089)  asistencia por clase
                                     ├─► ms-certificados   (8090)  emisión y verificación
                                     ├─► ms-recuperaciones (8091)  solicitudes de recuperación
                                     └─► ms-reportes       (8092)  reporte de ventas y rendimiento
```

**Comunicación REST entre microservicios** (con un token JWT de rol `SERVICIO`; las rutas `/interno/` no las publica el gateway):

| Microservicio | Llama a | Para |
|---|---|---|
| ms-matriculas | ms-cursos, ms-pagos | precio, cupo y estado del curso; registrar el pago de la venta |
| ms-devoluciones | ms-matriculas, ms-pagos | leer la matrícula, anularla y cerrar el pago |
| ms-calificaciones / ms-asistencia / ms-certificados / ms-recuperaciones | ms-matriculas | validar la matrícula y cambiar su estado académico |
| ms-docentes | ms-usuarios, ms-cursos | docentes activos y asignar el curso |
| ms-reportes | ms-matriculas, ms-pagos, ms-calificaciones, ms-asistencia | reunir los datos del reporte |

### Endpoints anónimos del gateway

El navegador solo ve `http://localhost:8080/api/v1/<código>` y el verbo HTTP: nunca el nombre del microservicio ni de la operación.
La traducción está en `api-gateway/src/main/resources/application.yml`.

| Código | Verbo | Microservicio | Operación |
|---|---|---|---|
| `C001` | POST | ms-auth | Iniciar sesion |
| `C002` | POST | ms-auth | Renovar token |
| `C010` | GET | ms-usuarios | Listar usuarios |
| `C011/{id}` | GET | ms-usuarios | Ver usuario |
| `C012` | POST | ms-usuarios | Registro de estudiante |
| `C013` | POST | ms-usuarios | Crear usuario (admin) |
| `C014/{id}` | PUT | ms-usuarios | Editar usuario |
| `C015/{id}` | DELETE | ms-usuarios | Eliminar usuario |
| `C016/{rol}` | GET | ms-usuarios | Usuarios por rol |
| `C020` | GET | ms-cursos | Catalogo de cursos |
| `C021/{id}` | GET | ms-cursos | Ver curso |
| `C022` | POST | ms-cursos | Crear curso |
| `C023/{id}` | PUT | ms-cursos | Editar curso |
| `C024/{id}` | DELETE | ms-cursos | Eliminar curso |
| `C030` | GET | ms-docentes | Docentes activos |
| `C031` | GET | ms-docentes | Carga academica |
| `C032` | GET | ms-docentes | Mis cursos (docente) |
| `C033/{idDocente}/{idCurso}` | PUT | ms-docentes | Asignar curso a docente |
| `C034/{idDocente}/{idCurso}` | DELETE | ms-docentes | Quitar curso a docente |
| `C040` | GET | ms-matriculas | Listar matriculas |
| `C041` | GET | ms-matriculas | Mis matriculas |
| `C042/{idCurso}` | GET | ms-matriculas | Matriculas de un curso |
| `C043/{idCurso}` | GET | ms-matriculas | Cupos de un curso |
| `C044` | POST | ms-matriculas | Comprar / matricularse |
| `C045/{id}` | PUT | ms-matriculas | Editar matricula |
| `C046/{id}` | DELETE | ms-matriculas | Eliminar matricula |
| `C050` | GET | ms-pagos | Listar pagos |
| `C051` | GET | ms-pagos | Mis pagos |
| `C052/{id}` | PUT | ms-pagos | Confirmar pago en efectivo |
| `C060` | GET | ms-devoluciones | Listar devoluciones |
| `C061` | GET | ms-devoluciones | Mis devoluciones |
| `C062` | POST | ms-devoluciones | Anular matricula (devolucion) |
| `C070` | GET | ms-calificaciones | Listar notas |
| `C071` | GET | ms-calificaciones | Mis notas |
| `C072` | POST | ms-calificaciones | Registrar notas |
| `C073/{id}` | PUT | ms-calificaciones | Editar notas |
| `C074/{id}` | DELETE | ms-calificaciones | Eliminar notas |
| `C080` | GET | ms-asistencia | Listar asistencia |
| `C081` | GET | ms-asistencia | Mi asistencia |
| `C082` | POST | ms-asistencia | Registrar asistencia |
| `C083/{id}` | PUT | ms-asistencia | Editar asistencia |
| `C084/{id}` | DELETE | ms-asistencia | Eliminar asistencia |
| `C090` | GET | ms-certificados | Listar certificados |
| `C091` | GET | ms-certificados | Mis certificados |
| `C092/{codigo}` | GET | ms-certificados | Verificar certificado |
| `C093` | POST | ms-certificados | Emitir certificado |
| `C094/{id}` | DELETE | ms-certificados | Eliminar (revocar) certificado |
| `C095/{id}` | PUT | ms-certificados | Reemitir certificado (nuevo código) |
| `C100` | GET | ms-recuperaciones | Listar recuperaciones |
| `C101` | GET | ms-recuperaciones | Mis recuperaciones |
| `C102` | POST | ms-recuperaciones | Solicitar recuperacion |
| `C103/{id}` | PUT | ms-recuperaciones | Aprobar recuperacion |
| `C104/{id}` | PUT | ms-recuperaciones | Rechazar recuperacion |
| `C110` | GET | ms-reportes | Reporte de ventas y rendimiento |

## Funcionalidades

- **Tienda / matrícula (venta):** el estudiante compra cursos; el backend valida cupos y curso activo, cobra el precio vigente y registra el pago.
- **Pagos:** tarjeta y débito quedan pagados; crédito en 1 a 12 cuotas; **efectivo** queda pendiente hasta que el administrador lo confirma en sucursal.
- **Anulación con devolución:** 100% si la matrícula aún no comienza, 50% si está en curso, 0% si el efectivo nunca se pagó.
- **Recuperación:** un curso reprobado permite solicitar recuperación; el administrador la aprueba (vuelve a En curso) o la rechaza.
- **Panel administrador:** CRUD de cursos, CRUD de usuarios, **docentes (carga académica: máx. 4 cursos activos y 160 horas)**, matrículas (vender, cambiar estado, confirmar pago, anular, recuperaciones, eliminar) y **reporte de ventas y rendimiento**.
- **Panel docente:** notas (POST/PUT/DELETE, promedio y estado automáticos), asistencia (POST/PUT/DELETE) y certificados (emitir POST, reemitir PUT, revocar DELETE).
- **Portal estudiante:** progreso, % de asistencia, estado de pago, certificados, anulación y solicitud de recuperación.
- **Seguridad:** JWT + roles ADMIN / DOCENTE / ESTUDIANTE en backend (Spring Security) y frontend (rutas protegidas).

## Cómo levantarlo en local

1. **Base de datos (MySQL / XAMPP)**
   - Base nueva: ejecutar `educapro_db.sql`.
   - Base existente: ejecutar `migracion_12_microservicios.sql` (se puede ejecutar más de una vez).
2. **Todo de una vez (Windows, desde la carpeta del proyecto):**
   ```
   powershell -ExecutionPolicy Bypass -File .\iniciar-todo.ps1    # compila y levanta los 13 servicios + frontend
   powershell -ExecutionPolicy Bypass -File .\probar-todo.ps1     # pruebas JUnit (12 ms) + Karma
   powershell -ExecutionPolicy Bypass -File .\detener-todo.ps1    # detiene todo
   ```
   Cada microservicio corre con 160 MB de memoria máxima. Swagger de cada uno: `http://localhost:<puerto>/swagger-ui.html`.
3. **Manual:** `mvnw package -DskipTests`, luego `java -jar <ms>/target/<ms>-0.0.1-SNAPSHOT.jar` por cada servicio;
   `cd frontend && npm install && npm run dev`.

## Usuarios de prueba (datos del caso)

| Rol | Correo | Contraseña |
|---|---|---|
| ADMIN | admin@educapro.cl | admin123 |
| DOCENTE | jlopez@educapro.cl | Docente123! |
| ESTUDIANTE | estudiante@gmail.com | Alumno2026 |

Las contraseñas del script se cifran con BCrypt automáticamente en el primer inicio de sesión.
