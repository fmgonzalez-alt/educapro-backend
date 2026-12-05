package com.educapro.ms_certificados;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CertificadoRepository extends JpaRepository<Certificado, Long> {
    List<Certificado> findByIdInscripcion(Long idInscripcion);
    List<Certificado> findByIdInscripcionIn(List<Long> ids);
    Optional<Certificado> findByCodigoVerificacion(String codigoVerificacion);
    boolean existsByIdInscripcion(Long idInscripcion);
}
