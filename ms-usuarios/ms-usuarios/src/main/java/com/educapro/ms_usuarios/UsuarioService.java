package com.educapro.ms_usuarios;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class UsuarioService {

    public static final Set<String> ROLES = Set.of("ADMIN", "DOCENTE", "ESTUDIANTE");

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<Usuario> listarTodos() { return repository.findAll(); }

    public Optional<Usuario> buscarPorId(Long id) { return repository.findById(id); }

    public Optional<Usuario> buscarPorEmail(String email) { return repository.findByEmail(email); }

    public List<Usuario> listarPorRol(String rol) { return repository.findByRol(rol.toUpperCase()); }

    /** Registro publico: SIEMPRE crea un ESTUDIANTE (el cliente no puede elegir su rol). */
    public Usuario registrar(Usuario u) {
        u.setRol("ESTUDIANTE");
        return crear(u);
    }

    /** Creacion por un ADMIN: permite elegir el rol (ADMIN, DOCENTE o ESTUDIANTE). */
    public Usuario crearComoAdmin(Usuario u) {
        if (u.getRol() == null || !ROLES.contains(u.getRol().toUpperCase())) {
            throw new IllegalArgumentException("Rol invalido. Use ADMIN, DOCENTE o ESTUDIANTE");
        }
        u.setRol(u.getRol().toUpperCase());
        return crear(u);
    }

    private Usuario crear(Usuario u) {
        validarCampos(u, true);
        if (repository.existsByEmail(u.getEmail())) throw new IllegalStateException("El email ya esta registrado");
        if (repository.existsByRut(u.getRut())) throw new IllegalStateException("El RUT ya esta registrado");
        u.setIdUsuario(null);
        u.setIdEstado(1);
        u.setPassword(passwordEncoder.encode(u.getPassword()));
        return repository.save(u);
    }

    public Optional<Usuario> actualizar(Long id, Usuario datos, boolean esAdmin) {
        return repository.findById(id).map(u -> {
            validarCampos(datos, false);
            u.setNombre(datos.getNombre());
            u.setApellido(datos.getApellido());
            if (datos.getEmail() != null && !datos.getEmail().equalsIgnoreCase(u.getEmail())) {
                if (repository.existsByEmail(datos.getEmail())) throw new IllegalStateException("El email ya esta registrado");
                u.setEmail(datos.getEmail());
            }
            if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
                validarPassword(datos.getPassword());
                u.setPassword(passwordEncoder.encode(datos.getPassword()));
            }
            // Solo un ADMIN puede cambiar rol, RUT o estado
            if (esAdmin) {
                if (datos.getRol() != null) {
                    if (!ROLES.contains(datos.getRol().toUpperCase())) throw new IllegalArgumentException("Rol invalido");
                    u.setRol(datos.getRol().toUpperCase());
                }
                if (datos.getRut() != null) u.setRut(datos.getRut());
                if (datos.getIdEstado() != null) u.setIdEstado(datos.getIdEstado());
            }
            return repository.save(u);
        });
    }

    public boolean eliminar(Long id) {
        if (!repository.existsById(id)) return false;
        repository.deleteById(id);
        return true;
    }

    /** Login con BCrypt. Si la clave aun estaba en texto plano (datos antiguos), la acepta y la migra a BCrypt. */
    public Optional<Usuario> login(String email, String password) {
        if (email == null || password == null) return Optional.empty();
        return repository.findByEmail(email).filter(u -> {
            if (u.getIdEstado() == null || u.getIdEstado() != 1) return false;
            String guardada = u.getPassword();
            if (guardada != null && guardada.startsWith("$2")) {
                return passwordEncoder.matches(password, guardada);
            }
            if (guardada != null && guardada.equals(password)) {
                u.setPassword(passwordEncoder.encode(password));
                repository.save(u);
                return true;
            }
            return false;
        });
    }

    private void validarCampos(Usuario u, boolean passwordObligatoria) {
        if (isBlank(u.getNombre()) || isBlank(u.getApellido())) throw new IllegalArgumentException("Nombre y apellido son obligatorios");
        if (isBlank(u.getEmail()) || !u.getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Email invalido");
        if (passwordObligatoria) {
            if (isBlank(u.getRut())) throw new IllegalArgumentException("El RUT es obligatorio");
            validarPassword(u.getPassword());
        }
    }

    private void validarPassword(String p) {
        if (p == null || p.length() < 6) throw new IllegalArgumentException("La contrasena debe tener al menos 6 caracteres");
    }

    private boolean isBlank(String s) { return s == null || s.isBlank(); }
}
