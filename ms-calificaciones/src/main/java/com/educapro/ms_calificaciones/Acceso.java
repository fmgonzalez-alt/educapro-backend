package com.educapro.ms_calificaciones;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

/** Ayudas de seguridad: quien es el usuario y si es personal del instituto. */
public final class Acceso {

    private Acceso() {}

    public static Long uid(Authentication auth) { return (Long) auth.getDetails(); }

    public static boolean tieneRol(Authentication auth, String... roles) {
        return auth.getAuthorities().stream().anyMatch(a -> {
            for (String r : roles) if (a.getAuthority().equals("ROLE_" + r)) return true;
            return false;
        });
    }

    /** ADMIN, DOCENTE u otro microservicio. */
    public static boolean esStaff(Authentication auth) { return tieneRol(auth, "ADMIN", "DOCENTE", "SERVICIO"); }

    /** Privacidad: un estudiante solo ve datos de SUS matriculas. */
    public static void verificarPropietario(Authentication auth, MatriculaClient.MatriculaInfo m) {
        if (esStaff(auth)) return;
        if (!m.idEstudiante().equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
    }
}
