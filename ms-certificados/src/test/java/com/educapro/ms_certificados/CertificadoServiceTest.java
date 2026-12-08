package com.educapro.ms_certificados;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CertificadoServiceTest {

    @Mock private CertificadoRepository repository;
    @Mock private MatriculaClient matriculaClient;
    @InjectMocks private CertificadoService service;

    private void matricula(int estado) {
        when(matriculaClient.obtener(10L)).thenReturn(new MatriculaClient.MatriculaInfo(10L, 2L, 1L, estado));
    }

    private Certificado solicitud() { Certificado c = new Certificado(); c.setIdInscripcion(10L); return c; }

    @Test
    void emitirGeneraCodigoYMarcaCertificado() {
        matricula(3);
        when(repository.save(any(Certificado.class))).thenAnswer(i -> i.getArgument(0));
        Certificado c = service.emitir(solicitud());
        assertTrue(c.getCodigoVerificacion().startsWith("CERT-"));
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.CERTIFICADO);
    }

    @Test
    void soloSeCertificaUnaMatriculaAprobada() {
        matricula(4);
        assertThrows(IllegalStateException.class, () -> service.emitir(solicitud()));
    }

    @Test
    void noSeEmiteDosVeces() {
        matricula(3);
        when(repository.existsByIdInscripcion(10L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.emitir(solicitud()));
    }

    @Test
    void eliminarDevuelveLaMatriculaAAprobado() {
        matricula(5);
        Certificado c = solicitud(); c.setIdCertificado(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        assertTrue(service.eliminar(1L));
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.APROBADO);
    }

    @Test
    void reemitirCambiaElCodigoDeVerificacion() {
        Certificado c = solicitud(); c.setIdCertificado(4L); c.setCodigoVerificacion("CERT-ANTIGUO");
        when(repository.findById(4L)).thenReturn(Optional.of(c));
        when(repository.save(any(Certificado.class))).thenAnswer(i -> i.getArgument(0));
        Certificado r = service.reemitir(4L).orElseThrow();
        assertNotEquals("CERT-ANTIGUO", r.getCodigoVerificacion());
        assertTrue(r.getCodigoVerificacion().startsWith("CERT-"));
    }
}
