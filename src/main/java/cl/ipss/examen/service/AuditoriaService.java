package cl.ipss.examen.service;

import cl.ipss.examen.dto.AlbumResponseDTO;
import cl.ipss.examen.dto.LaminaResponseDTO;
import cl.ipss.examen.model.Auditoria;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;

/** Guarda instantáneas inmutables de los DTO dentro de la transacción de escritura. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AuditoriaService {
    private final EntityManager em;
    private final ObjectMapper json;

    public void album(AlbumResponseDTO antes, AlbumResponseDTO despues) {
        Long id = Objects.requireNonNullElse(antes, despues).id();
        registrar("ALBUM", id, id, antes, despues);
    }

    public void lamina(LaminaResponseDTO antes, LaminaResponseDTO despues) {
        var registro = Objects.requireNonNullElse(antes, despues);
        registrar("LAMINA", registro.id(), registro.albumId(), antes, despues);
    }

    private void registrar(String entidad, Long id, Long albumId, Object antes, Object despues) {
        if (Objects.equals(antes, despues)) return;
        em.persist(new Auditoria(entidad, id, albumId,
                antes == null ? null : json.writeValueAsString(antes),
                despues == null ? null : json.writeValueAsString(despues)));
    }
}
