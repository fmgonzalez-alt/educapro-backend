package com.educapro.ms_auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired private CredencialRepository repository;
    @Autowired private PasswordEncoder passwordEncoder;

    /**
     * Login con BCrypt. Reglas: el usuario debe estar activo (estado 1).
     * Si la clave aun estaba en texto plano (datos antiguos), se acepta una vez y se migra a BCrypt.
     */
    public Optional<Credencial> login(String email, String password) {
        if (email == null || password == null) return Optional.empty();
        return repository.findByEmail(email.trim()).filter(u -> {
            if (!activo(u)) return false;
            String guardada = u.getPassword();
            if (guardada != null && guardada.startsWith("$2")) return passwordEncoder.matches(password, guardada);
            if (guardada != null && guardada.equals(password)) {
                u.setPassword(passwordEncoder.encode(password));
                repository.save(u);
                return true;
            }
            return false;
        });
    }

    /** Renovar sesion: el usuario del token debe seguir existiendo y activo. */
    public Optional<Credencial> renovar(String email) {
        return repository.findByEmail(email).filter(this::activo);
    }

    private boolean activo(Credencial u) { return u.getIdEstado() != null && u.getIdEstado() == 1; }
}
