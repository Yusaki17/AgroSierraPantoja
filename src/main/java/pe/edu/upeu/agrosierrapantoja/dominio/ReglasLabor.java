package pe.edu.upeu.agrosierrapantoja.dominio;

import pe.edu.upeu.agrosierrapantoja.dominio.error.ConflictoNegocio;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ParametrosInvalidos;
import java.math.BigDecimal;
import java.util.Map;

public final class ReglasLabor {
    private ReglasLabor() {}

    public static void validarRegistro(Lote lote, TipoLabor tipo, double cantidad) {
        if (lote.isCampaniaCerrada()) {
            throw new ConflictoNegocio("No se puede registrar una labor: la campaña del lote está cerrada");
        }
        if (!Double.isFinite(cantidad) || cantidad <= 0) {
            throw new ParametrosInvalidos(Map.of("cantidad", "La cantidad debe ser un número finito mayor que cero"));
        }
        if (tipo == TipoLabor.FUMIGACION) {
            var maxima = BigDecimal.valueOf(lote.getDosisMaximaPorHectarea())
                    .multiply(BigDecimal.valueOf(lote.getHectareas()));
            if (BigDecimal.valueOf(cantidad).compareTo(maxima) > 0) {
                throw new ParametrosInvalidos(Map.of("cantidad",
                        "La fumigación no puede superar " + maxima.stripTrailingZeros().toPlainString() + " para este lote"));
            }
        }
    }
}
