package pe.edu.upeu.agrosierrapantoja.web.dto;

import pe.edu.upeu.agrosierrapantoja.dominio.Labor;
import pe.edu.upeu.agrosierrapantoja.dominio.TipoLabor;
import java.time.LocalDate;

public record LaborRespuesta(Long id, Long loteId, TipoLabor tipo, LocalDate fecha,
                             String responsable, double cantidad, String observacion, boolean pendiente) {
    public static LaborRespuesta desde(Labor labor) {
        return new LaborRespuesta(labor.getId(), labor.getLote().getId(), labor.getTipo(), labor.getFecha(),
                labor.getResponsable().getUsuario(), labor.getCantidad(), labor.getObservacion(), false);
    }
}
