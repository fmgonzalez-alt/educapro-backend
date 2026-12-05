package com.educapro.ms_usuarios;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Gestion de usuarios y roles (el inicio de sesion esta en ms-auth)")
public class UsuarioController {

    @Autowired private UsuarioService service;

    @GetMapping
    @Operation(summary = "Listar todos los usuarios (ADMIN)")
    public List<Usuario> listarTodos() { return service.listarTodos(); }

    @GetMapping("/rol/{rol}")
    @Operation(summary = "Listar usuarios por rol (ADMIN o DOCENTE)")
    public List<Usuario> listarPorRol(@PathVariable String rol) { return service.listarPorRol(rol); }

    @GetMapping("/docentes")
    @Operation(summary = "Listar docentes activos: solo id y nombre (publico, para el catalogo y la asignacion de cursos)")
    public List<Map<String, Object>> listarDocentes() {
        return service.listarDocentesActivos().stream().map(u -> {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("idUsuario", u.getIdUsuario());
            d.put("nombre", u.getNombre());
            d.put("apellido", u.getApellido());
            return d;
        }).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener usuario por ID (ADMIN o el propio usuario)")
    public ResponseEntity<Usuario> obtenerPorId(@PathVariable Long id, Authentication auth) {
        validarPropietarioOAdmin(auth, id);
        return service.buscarPorId(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Registro publico de estudiante (el rol siempre es ESTUDIANTE)")
    public ResponseEntity<Usuario> registrar(@RequestBody Usuario usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(usuario));
    }

    @PostMapping("/admin")
    @Operation(summary = "Crear usuario con rol a eleccion (ADMIN)")
    public ResponseEntity<Usuario> crearComoAdmin(@RequestBody Usuario usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearComoAdmin(usuario));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar usuario (ADMIN, o el propio usuario sin poder cambiar su rol)")
    public ResponseEntity<Usuario> actualizar(@PathVariable Long id, @RequestBody Usuario usuario, Authentication auth) {
        validarPropietarioOAdmin(auth, id);
        return service.actualizar(id, usuario, esAdmin(auth))
                .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar usuario (ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth) {
        // Regla: el administrador no puede eliminar su propia cuenta (evita quedar sin administrador)
        if (auth != null && id.equals(auth.getDetails())) throw new IllegalStateException("No puedes eliminar tu propia cuenta");
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    private boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void validarPropietarioOAdmin(Authentication auth, Long id) {
        boolean propio = auth != null && id.equals(auth.getDetails());
        if (!esAdmin(auth) && !propio) throw new AccessDeniedException("Sin permisos");
    }
}
