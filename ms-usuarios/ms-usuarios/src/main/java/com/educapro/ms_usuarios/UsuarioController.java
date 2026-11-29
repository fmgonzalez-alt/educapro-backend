package com.educapro.ms_usuarios;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios y Autenticacion", description = "Gestion de usuarios, roles y tokens JWT")
public class UsuarioController {

    @Autowired private UsuarioService service;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping
    @Operation(summary = "Listar todos los usuarios (ADMIN)")
    public List<Usuario> listarTodos() { return service.listarTodos(); }

    @GetMapping("/rol/{rol}")
    @Operation(summary = "Listar usuarios por rol (ADMIN)")
    public List<Usuario> listarPorRol(@PathVariable String rol) { return service.listarPorRol(rol); }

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
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion y obtener token JWT")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        return service.login(credenciales.get("email"), credenciales.get("password"))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(respuestaSesion(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("mensaje", "Credenciales invalidas o usuario inactivo")));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el token JWT (requiere un token valido y vigente)")
    public ResponseEntity<?> refresh(Authentication auth) {
        return service.buscarPorEmail((String) auth.getPrincipal())
                .filter(u -> u.getIdEstado() != null && u.getIdEstado() == 1)
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(respuestaSesion(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("mensaje", "Usuario no disponible")));
    }

    private Map<String, Object> respuestaSesion(Usuario u) {
        Map<String, Object> r = new HashMap<>();
        r.put("token", jwtUtil.generarToken(u));
        r.put("idUsuario", u.getIdUsuario());
        r.put("nombre", u.getNombre());
        r.put("apellido", u.getApellido());
        r.put("email", u.getEmail());
        r.put("rut", u.getRut());
        r.put("rol", u.getRol());
        return r;
    }

    private boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void validarPropietarioOAdmin(Authentication auth, Long id) {
        boolean propio = auth != null && id.equals(auth.getDetails());
        if (!esAdmin(auth) && !propio) throw new AccessDeniedException("Sin permisos");
    }
}
