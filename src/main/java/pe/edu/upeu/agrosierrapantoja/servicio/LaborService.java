package pe.edu.upeu.agrosierrapantoja.servicio;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.dominio.*;
import pe.edu.upeu.agrosierrapantoja.dominio.error.*;
import pe.edu.upeu.agrosierrapantoja.repositorio.*;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class LaborService {
    private final LaborRepository labores;
    private final LoteRepository lotes;
    private final UsuarioRepository usuarios;
    private final Clock reloj;
    private final SolicitudLaborRepository solicitudes;

    public LaborService(LaborRepository labores, LoteRepository lotes, UsuarioRepository usuarios, Clock reloj,
                        SolicitudLaborRepository solicitudes) {
        this.labores = labores;
        this.lotes = lotes;
        this.usuarios = usuarios;
        this.reloj = reloj;
        this.solicitudes = solicitudes;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('LABOR_LEER')")
    public PaginaRespuesta<LaborRespuesta> listar(Long loteId, int pagina, int tamanio) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (pagina < 0) errores.put("pagina", "La página debe ser cero o mayor");
        if (tamanio < 1 || tamanio > 100) errores.put("tamanio", "El tamaño debe estar entre 1 y 100");
        if (!errores.isEmpty()) throw new ParametrosInvalidos(errores);
        if (!lotes.existsById(loteId)) throw new RecursoNoEncontrado("El lote solicitado no existe");
        var orden = Sort.by(Sort.Direction.DESC, "fecha", "id");
        return PaginaRespuesta.desde(labores.findByLoteId(loteId, PageRequest.of(pagina, tamanio, orden))
                .map(LaborRespuesta::desde));
    }

    @Transactional
    @PreAuthorize("hasAuthority('LABOR_CREAR')")
    public LaborRespuesta registrar(LaborSolicitud solicitud, Long usuarioId, String clave) {
        ClaveSolicitud.validar(clave);
        String huella = clave == null ? null : ClaveSolicitud.huella(solicitud);
        var lote = lotes.buscarParaActualizar(solicitud.loteId())
                .orElseThrow(() -> new RecursoNoEncontrado("El lote solicitado no existe"));
        if (clave != null) {
            var anterior = solicitudes.findByUsuarioIdAndClave(usuarioId, clave);
            if (anterior.isPresent()) {
                if (!anterior.get().getHuella().equals(huella)) {
                    throw new ConflictoNegocio("La clave de solicitud ya se usó con otros datos");
                }
                return LaborRespuesta.desde(labores.findById(anterior.get().getLaborId())
                        .orElseThrow(() -> new ConflictoNegocio("La solicitud ya se atendió y la labor original fue eliminada")));
            }
        }
        ReglasLabor.validarRegistro(lote, solicitud.tipo(), solicitud.cantidad());
        var responsable = usuarios.findById(usuarioId)
                .orElseThrow(() -> new BadCredentialsException("Usuario no disponible"));
        var labor = new Labor(lote, solicitud.tipo(), solicitud.fecha(), responsable, solicitud.cantidad(),
                solicitud.observacion() == null ? "" : solicitud.observacion().trim(), reloj.instant());
        labores.save(labor);
        if (clave != null) solicitudes.saveAndFlush(new SolicitudLabor(usuarioId, clave, huella, labor.getId()));
        return LaborRespuesta.desde(labor);
    }

    @Transactional
    @PreAuthorize("hasAuthority('LABOR_EDITAR')")
    public LaborRespuesta corregir(Long id, LaborCorreccionSolicitud solicitud, Long usuarioId) {
        var labor = bloquearLabor(id);
        var usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new BadCredentialsException("Usuario no disponible"));
        ReglasLabor.validarCorreccion(labor, usuarioId, usuario.getRol().isEdicionLaboresGlobal(), reloj.instant());
        ReglasLabor.validarRegistro(labor.getLote(), solicitud.tipo(), solicitud.cantidad());
        labor.corregir(solicitud.tipo(), solicitud.fecha(), solicitud.cantidad(),
                solicitud.observacion() == null ? "" : solicitud.observacion().trim());
        return LaborRespuesta.desde(labor);
    }

    @Transactional
    @PreAuthorize("hasAuthority('LABOR_ELIMINAR')")
    public void eliminar(Long id) {
        labores.delete(bloquearLabor(id));
    }

    private Labor bloquearLabor(Long id) {
        var loteId = labores.buscarLoteId(id)
                .orElseThrow(() -> new RecursoNoEncontrado("La labor solicitada no existe"));
        // Todas las escrituras toman primero el lote para coordinarse con el cierre de campaña.
        lotes.buscarParaActualizar(loteId)
                .orElseThrow(() -> new RecursoNoEncontrado("El lote solicitado no existe"));
        return labores.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontrado("La labor solicitada no existe"));
    }

}
