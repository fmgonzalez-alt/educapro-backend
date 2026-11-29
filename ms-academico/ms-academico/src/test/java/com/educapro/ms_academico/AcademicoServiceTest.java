package com.educapro.ms_academico;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicoServiceTest {

    @Mock private InscripcionRepository inscripcionRepo;
    @Mock private AsistenciaRepository asistenciaRepo;
    @Mock private CalificacionRepository calificacionRepo;
    @Mock private CertificadoRepository certificadoRepo;
    @InjectMocks private AcademicoService service;

    private Inscripcion inscripcion(int estado) {
        Inscripcion i = new Inscripcion();
        i.setIdInscripcion(10L); i.setIdEstudiante(2L); i.setIdCurso(1L); i.setIdEstado(estado);
        return i;
    }

    private Calificacion notas(String n1, String n2, String n3) {
        Calificacion c = new Calificacion();
        c.setIdInscripcion(10L);
        c.setNota1(new BigDecimal(n1)); c.setNota2(new BigDecimal(n2)); c.setNota3(new BigDecimal(n3));
        return c;
    }

    @Test
    void promedioAprobadoActualizaEstadoDeInscripcion() {
        Inscripcion ins = inscripcion(1);
        when(inscripcionRepo.findById(10L)).thenReturn(Optional.of(ins));
        when(calificacionRepo.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));
        Calificacion r = service.guardarCalificacion(notas("5.0", "6.0", "4.0"));
        assertEquals(new BigDecimal("5.0"), r.getPromedioFinal());
        assertEquals(AcademicoService.APROBADO, ins.getIdEstado());
    }

    @Test
    void promedioBajo4MarcaReprobado() {
        Inscripcion ins = inscripcion(1);
        when(inscripcionRepo.findById(10L)).thenReturn(Optional.of(ins));
        when(calificacionRepo.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));
        Calificacion r = service.guardarCalificacion(notas("3.0", "3.5", "3.9"));
        assertEquals(AcademicoService.REPROBADO, r.getIdEstado());
        assertEquals(AcademicoService.REPROBADO, ins.getIdEstado());
    }

    @Test
    void notaFueraDeRangoEsRechazada() {
        when(inscripcionRepo.findById(10L)).thenReturn(Optional.of(inscripcion(1)));
        assertThrows(IllegalArgumentException.class, () -> service.guardarCalificacion(notas("7.5", "5.0", "5.0")));
    }

    @Test
    void noPermiteInscripcionDuplicada() {
        when(inscripcionRepo.existsByIdEstudianteAndIdCurso(2L, 1L)).thenReturn(true);
        Inscripcion ins = new Inscripcion(); ins.setIdEstudiante(2L); ins.setIdCurso(1L);
        assertThrows(IllegalStateException.class, () -> service.crearInscripcion(ins));
    }

    @Test
    void certificadoSoloParaInscripcionAprobada() {
        when(inscripcionRepo.findById(10L)).thenReturn(Optional.of(inscripcion(1)));
        Certificado c = new Certificado(); c.setIdInscripcion(10L);
        assertThrows(IllegalStateException.class, () -> service.emitirCertificado(c));
    }

    @Test
    void emitirCertificadoGeneraCodigoYMarcaCertificado() {
        Inscripcion ins = inscripcion(AcademicoService.APROBADO);
        when(inscripcionRepo.findById(10L)).thenReturn(Optional.of(ins));
        when(certificadoRepo.existsByIdInscripcion(10L)).thenReturn(false);
        when(certificadoRepo.save(any(Certificado.class))).thenAnswer(i -> i.getArgument(0));
        Certificado c = new Certificado(); c.setIdInscripcion(10L);
        Certificado r = service.emitirCertificado(c);
        assertTrue(r.getCodigoVerificacion().startsWith("CERT-"));
        assertEquals(AcademicoService.CERTIFICADO, ins.getIdEstado());
    }
}
