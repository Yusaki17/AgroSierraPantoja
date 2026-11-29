package pe.edu.upeu.agrosierrapantoja.dominio;

import pe.edu.upeu.agrosierrapantoja.dominio.error.ConflictoNegocio;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ParametrosInvalidos;
import pe.edu.upeu.agrosierrapantoja.dominio.error.SinPermiso;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.util.Map;

public final class ReglasLabor {
    private ReglasLabor() {}

    public static void validarRegistro(Lote lote, TipoLabor tipo, double cantidad) {
        if (lote.isCampaniaCerrada()) {
            throw new ConflictoNegocio("La campaña está cerrada: no se pueden registrar ni corregir labores en este lote");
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

    public static void validarCorreccion(Labor labor, Long usuarioId, boolean alcanceGlobal, Instant ahora) {
        if (alcanceGlobal) return;
        if (!labor.getResponsable().getId().equals(usuarioId)) {
            throw new SinPermiso("Solo puedes corregir las labores que registraste");
        }
        if (ahora.isBefore(labor.getRegistradaEn()) ||
                ahora.isAfter(labor.getRegistradaEn().plus(24, ChronoUnit.HOURS))) {
            throw new SinPermiso("El plazo de 24 horas para corregir esta labor ha terminado");
        }
    }

}
