package pe.edu.upeu.agrosierrapantoja.web.dto;

import pe.edu.upeu.agrosierrapantoja.dominio.Lote;

public record LoteRespuesta(Long id, String codigo, String nombre, double hectareas, String cultivo,
                            String valle, boolean campaniaCerrada, double dosisMaximaPorHectarea) {
    public static LoteRespuesta desde(Lote lote) {
        return new LoteRespuesta(lote.getId(), lote.getCodigo(), lote.getNombre(), lote.getHectareas(),
                lote.getCultivo(), lote.getValle(), lote.isCampaniaCerrada(), lote.getDosisMaximaPorHectarea());
    }
}
