package pe.edu.upeu.agrosierrapantoja.dominio;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ConflictoNegocio;
import static org.junit.jupiter.api.Assertions.*;

class CierreCampaniaTest {
    private Lote lote(boolean cerrada) {
        return new Lote("P-1", "Prueba", 2, "Maíz", "Moche", cerrada, 1.5);
    }

    @Test void cierraUnaCampaniaAbiertaConCosecha() {
        var lote = lote(false);
        lote.cerrarCampania(true);
        assertTrue(lote.isCampaniaCerrada());
    }

    @Test void rechazaSinCosechaYConservaLaCampaniaAbierta() {
        var lote = lote(false);
        assertThrows(ConflictoNegocio.class, () -> lote.cerrarCampania(false));
        assertFalse(lote.isCampaniaCerrada());
    }

    @Test void rechazaUnSegundoCierreYConservaElEstado() {
        var lote = lote(true);
        assertThrows(ConflictoNegocio.class, () -> lote.cerrarCampania(true));
        assertTrue(lote.isCampaniaCerrada());
    }
}
