package pe.edu.upeu.agrosierrapantoja.dominio;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.agrosierrapantoja.dominio.error.*;
import static org.junit.jupiter.api.Assertions.*;

class ReglasLaborTest {
    private Lote lote(boolean cerrada) {
        return new Lote("PR-01", "Prueba", 3.0, "Maíz", "Moche", cerrada, 0.3);
    }

    @Test void campaniaCerradaImpideCualquierRegistro() {
        for (var tipo : TipoLabor.values()) {
            assertThrows(ConflictoNegocio.class, () -> ReglasLabor.validarRegistro(lote(true), tipo, 0.5));
        }
    }

    @Test void aceptaLimiteDecimalExactoDeFumigacion() {
        assertDoesNotThrow(() -> ReglasLabor.validarRegistro(lote(false), TipoLabor.FUMIGACION, 0.9));
    }

    @Test void excesoDeDosisIndicaElCampoCantidad() {
        var error = assertThrows(ParametrosInvalidos.class,
                () -> ReglasLabor.validarRegistro(lote(false), TipoLabor.FUMIGACION, 0.91));
        assertTrue(error.getCampos().containsKey("cantidad"));
    }

    @Test void limiteDeDosisNoSeAplicaARiegoOCosecha() {
        assertDoesNotThrow(() -> ReglasLabor.validarRegistro(lote(false), TipoLabor.RIEGO, 10));
        assertDoesNotThrow(() -> ReglasLabor.validarRegistro(lote(false), TipoLabor.COSECHA, 10));
    }

    @Test void rechazaCantidadesNoPositivasONoFinitas() {
        for (double valor : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(ParametrosInvalidos.class, () -> ReglasLabor.validarRegistro(lote(false), TipoLabor.RIEGO, valor));
        }
    }
}
