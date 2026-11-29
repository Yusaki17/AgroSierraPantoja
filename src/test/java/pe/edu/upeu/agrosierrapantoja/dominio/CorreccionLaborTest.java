package pe.edu.upeu.agrosierrapantoja.dominio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;
import pe.edu.upeu.agrosierrapantoja.dominio.error.SinPermiso;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import static org.junit.jupiter.api.Assertions.*;

class CorreccionLaborTest {
    private final Instant registro = Instant.parse("2026-11-29T12:00:00Z");

    private Labor labor() {
        var usuario = new Usuario("tecnico1", "hash-prueba", BeanUtils.instantiateClass(Rol.class));
        ReflectionTestUtils.setField(usuario, "id", 1L);
        return new Labor(new Lote("P-1", "Prueba", 2, "Maíz", "Moche", false, 1.5),
                TipoLabor.RIEGO, LocalDate.parse("2026-01-01"), usuario, 1, "", registro);
    }

    @Test void permiteCorregirPropiaDentroDelPlazo() {
        assertDoesNotThrow(() -> ReglasLabor.validarCorreccion(labor(), 1L, false, registro.plusSeconds(1)));
    }

    @Test void permiteElLimiteExactoDeVeinticuatroHoras() {
        assertDoesNotThrow(() -> ReglasLabor.validarCorreccion(labor(), 1L, false, registro.plus(24, ChronoUnit.HOURS)));
    }

    @Test void rechazaPasadoElPlazoAunqueLaFechaDeLaborSeaOtra() {
        assertThrows(SinPermiso.class, () -> ReglasLabor.validarCorreccion(labor(), 1L, false,
                registro.plus(24, ChronoUnit.HOURS).plusNanos(1)));
    }

    @Test void rechazaLaborAjenaAunqueSeaReciente() {
        assertThrows(SinPermiso.class, () -> ReglasLabor.validarCorreccion(labor(), 2L, false, registro.plusSeconds(1)));
    }

    @Test void alcanceGlobalPermiteCorregirLaborAjenaFueraDelPlazo() {
        assertDoesNotThrow(() -> ReglasLabor.validarCorreccion(labor(), 2L, true, registro.plus(4, ChronoUnit.DAYS)));
    }

    @Test void corregirNoCambiaAutorLoteNiHoraDeRegistro() {
        var labor = labor();
        var lote = labor.getLote();
        var autor = labor.getResponsable();
        labor.corregir(TipoLabor.COSECHA, LocalDate.parse("2026-02-01"), 2, "Corregido");
        assertSame(lote, labor.getLote());
        assertSame(autor, labor.getResponsable());
        assertEquals(registro, labor.getRegistradaEn());
        assertEquals(TipoLabor.COSECHA, labor.getTipo());
        assertEquals(2, labor.getCantidad());
    }

    @Test void rechazaUnRelojAnteriorAlRegistro() {
        assertThrows(SinPermiso.class, () -> ReglasLabor.validarCorreccion(labor(), 1L, false, registro.minusSeconds(1)));
    }
}
