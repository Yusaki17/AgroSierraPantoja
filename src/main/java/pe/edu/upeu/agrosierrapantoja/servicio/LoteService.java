package pe.edu.upeu.agrosierrapantoja.servicio;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.dominio.Lote;
import pe.edu.upeu.agrosierrapantoja.dominio.TipoLabor;
import pe.edu.upeu.agrosierrapantoja.repositorio.LaborRepository;
import pe.edu.upeu.agrosierrapantoja.dominio.error.*;
import pe.edu.upeu.agrosierrapantoja.repositorio.LoteRepository;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAuthority('LOTE_LEER')")
public class LoteService {
    private final LoteRepository lotes;
    private final LaborRepository labores;
    public LoteService(LoteRepository lotes, LaborRepository labores) {
        this.lotes = lotes;
        this.labores = labores;
    }

    public PaginaRespuesta<LoteRespuesta> listar(int pagina, int tamanio, String valle, Boolean campaniaCerrada) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (pagina < 0) errores.put("pagina", "La página debe ser cero o mayor");
        if (tamanio < 1 || tamanio > 100) errores.put("tamanio", "El tamaño debe estar entre 1 y 100");
        if (!errores.isEmpty()) throw new ParametrosInvalidos(errores);
        Specification<Lote> filtro = (raiz, consulta, constructor) -> {
            var condiciones = new ArrayList<Predicate>();
            if (valle != null && !valle.isBlank()) {
                condiciones.add(constructor.equal(constructor.lower(raiz.get("valle")),
                        valle.trim().toLowerCase(Locale.ROOT)));
            }
            if (campaniaCerrada != null) condiciones.add(constructor.equal(raiz.get("campaniaCerrada"), campaniaCerrada));
            return constructor.and(condiciones.toArray(Predicate[]::new));
        };
        var orden = Sort.by("codigo").ascending().and(Sort.by("id").ascending());
        return PaginaRespuesta.desde(lotes.findAll(filtro, PageRequest.of(pagina, tamanio, orden))
                .map(LoteRespuesta::desde));
    }

    public LoteRespuesta detalle(Long id) {
        return LoteRespuesta.desde(lotes.findById(id)
                .orElseThrow(() -> new RecursoNoEncontrado("El lote solicitado no existe")));
    }

    @Transactional
    @PreAuthorize("hasAuthority('CAMPANIA_CERRAR')")
    public LoteRespuesta cerrarCampania(Long id) {
        var lote = lotes.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontrado("El lote solicitado no existe"));
        lote.cerrarCampania(labores.existsByLoteIdAndTipo(id, TipoLabor.COSECHA));
        return LoteRespuesta.desde(lote);
    }

}
