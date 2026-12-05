package com.educapro.ms_docentes;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Carga academica y asignacion de docentes (problematica del caso: el coordinador no sabe que curso dicta cada profesor).
 * Reglas: el docente debe estar activo, maximo 4 cursos activos y 160 horas por docente.
 */
@Service
public class DocenteService {

    public static final int MAX_CURSOS_ACTIVOS = 4;
    public static final int MAX_HORAS = 160;

    @Autowired private UsuarioClient usuarioClient;
    @Autowired private CursoClient cursoClient;

    public List<UsuarioClient.DocenteInfo> docentes() { return usuarioClient.docentesActivos(); }

    /** Por cada docente: cursos activos que dicta, total de horas y si aun puede recibir cursos. */
    public List<Map<String, Object>> cargaAcademica() {
        List<CursoClient.CursoInfo> cursos = cursoClient.cursos();
        List<Map<String, Object>> r = new ArrayList<>();
        for (UsuarioClient.DocenteInfo d : usuarioClient.docentesActivos()) {
            List<CursoClient.CursoInfo> suyos = cursos.stream()
                    .filter(c -> c.activo() && d.idUsuario().equals(c.idDocente())).toList();
            int horas = suyos.stream().mapToInt(CursoClient.CursoInfo::duracionHoras).sum();
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("idDocente", d.idUsuario());
            fila.put("nombre", d.nombre() + " " + d.apellido());
            fila.put("cursos", suyos.stream().map(c -> Map.of("idCurso", c.idCurso(), "codigo", String.valueOf(c.codigo()), "nombre", c.nombre())).toList());
            fila.put("totalCursos", suyos.size());
            fila.put("totalHoras", horas);
            fila.put("disponible", suyos.size() < MAX_CURSOS_ACTIVOS && horas < MAX_HORAS);
            r.add(fila);
        }
        r.sort(Comparator.comparing(f -> (String) f.get("nombre")));
        return r;
    }

    public List<CursoClient.CursoInfo> cursosSinDocente() {
        return cursoClient.cursos().stream().filter(c -> c.activo() && c.idDocente() == null).toList();
    }

    public List<CursoClient.CursoInfo> cursosDeDocente(Long idDocente) {
        return cursoClient.cursos().stream().filter(c -> idDocente.equals(c.idDocente())).toList();
    }

    public CursoClient.CursoInfo asignar(Long idDocente, Long idCurso) {
        usuarioClient.docentesActivos().stream().filter(d -> d.idUsuario().equals(idDocente)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El docente no existe o esta inactivo"));
        CursoClient.CursoInfo curso = cursoClient.curso(idCurso);
        if (idDocente.equals(curso.idDocente())) throw new IllegalStateException("El docente ya dicta este curso");
        List<CursoClient.CursoInfo> actuales = cursoClient.cursos().stream()
                .filter(c -> c.activo() && idDocente.equals(c.idDocente())).toList();
        if (curso.activo()) {
            if (actuales.size() >= MAX_CURSOS_ACTIVOS) {
                throw new IllegalStateException("El docente ya tiene " + MAX_CURSOS_ACTIVOS + " cursos activos (carga maxima)");
            }
            int horas = actuales.stream().mapToInt(CursoClient.CursoInfo::duracionHoras).sum() + curso.duracionHoras();
            if (horas > MAX_HORAS) throw new IllegalStateException("La carga del docente superaria las " + MAX_HORAS + " horas");
        }
        cursoClient.asignarDocente(idCurso, idDocente);
        return cursoClient.curso(idCurso);
    }

    public void quitar(Long idDocente, Long idCurso) {
        CursoClient.CursoInfo curso = cursoClient.curso(idCurso);
        if (!idDocente.equals(curso.idDocente())) throw new IllegalStateException("El docente no dicta este curso");
        cursoClient.asignarDocente(idCurso, null);
    }
}
