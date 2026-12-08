package com.educapro.ms_certificados;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.educapro.ms_certificados.MatriculaClient.*;

/** Certificados: se emiten solo a matriculas Aprobadas, una vez, con codigo de verificacion publico. */
@Service
public class CertificadoService {

    @Autowired private CertificadoRepository repository;
    @Autowired private MatriculaClient matriculaClient;

    public List<Certificado> listar() { return repository.findAll(); }
    public Optional<Certificado> verificar(String codigo) { return repository.findByCodigoVerificacion(codigo); }
    public List<Certificado> deEstudiante(Long idEstudiante) {
        List<Long> ids = matriculaClient.idsDeEstudiante(idEstudiante);
        return ids.isEmpty() ? List.of() : repository.findByIdInscripcionIn(ids);
    }

    public Certificado emitir(Certificado cert) {
        MatriculaInfo m = matriculaClient.obtener(cert.getIdInscripcion());
        if (!m.tieneEstado(APROBADO)) throw new IllegalStateException("Solo se puede certificar una inscripcion en estado Aprobado");
        if (repository.existsByIdInscripcion(m.idInscripcion())) throw new IllegalStateException("La inscripcion ya tiene un certificado emitido");
        cert.setIdCertificado(null);
        cert.setCodigoVerificacion("CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        cert.setIdEstado(CERTIFICADO);
        Certificado guardado = repository.save(cert);
        matriculaClient.cambiarEstado(m.idInscripcion(), CERTIFICADO);
        return guardado;
    }

    /** Reemitir (PUT): genera un nuevo codigo de verificacion, por ejemplo si el anterior se extravio. */
    public Optional<Certificado> reemitir(Long id) {
        return repository.findById(id).map(cert -> {
            cert.setCodigoVerificacion("CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            return repository.save(cert);
        });
    }

    /** Al eliminar un certificado la matricula vuelve a Aprobado. */
    public boolean eliminar(Long id) {
        Optional<Certificado> c = repository.findById(id);
        if (c.isEmpty()) return false;
        MatriculaInfo m = matriculaClient.obtener(c.get().getIdInscripcion());
        if (m.tieneEstado(CERTIFICADO)) matriculaClient.cambiarEstado(m.idInscripcion(), APROBADO);
        repository.deleteById(id);
        return true;
    }
}
