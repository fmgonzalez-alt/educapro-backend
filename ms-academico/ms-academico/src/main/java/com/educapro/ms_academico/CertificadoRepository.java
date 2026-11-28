package com.educapro.ms_academico;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CertificadoRepository extends JpaRepository<Certificado, Long> {
    List<Certificado> findByIdInscripcion(Long idInscripcion);
    Optional<Certificado> findByCodigoVerificacion(String codigoVerificacion);
}