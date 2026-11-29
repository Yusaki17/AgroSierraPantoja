package pe.edu.upeu.agrosierrapantoja.servicio;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.agrosierrapantoja.dominio.TipoLabor;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ParametrosInvalidos;
import pe.edu.upeu.agrosierrapantoja.web.dto.LaborSolicitud;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ClaveSolicitudTest {
    private LaborSolicitud solicitud(double cantidad, String observacion) {
        return new LaborSolicitud(1L, TipoLabor.RIEGO, LocalDate.parse("2026-11-29"), cantidad, observacion);
    }

    @Test void admiteClaveOpcionalYUuid() {
        assertDoesNotThrow(() -> ClaveSolicitud.validar(null));
        assertDoesNotThrow(() -> ClaveSolicitud.validar("ae067466-c346-452c-bd0a-6cd6027e421e"));
    }

    @Test void rechazaClaveVaciaConEspaciosOExcesiva() {
        for (String clave : new String[]{"", "clave invalida", "x".repeat(101)}) {
            var error = assertThrows(ParametrosInvalidos.class, () -> ClaveSolicitud.validar(clave));
            assertTrue(error.getCampos().containsKey("claveSolicitud"));
        }
    }

    @Test void normalizaObservacionIgualQueElRegistro() {
        assertEquals(ClaveSolicitud.huella(solicitud(1, " dato ")), ClaveSolicitud.huella(solicitud(1, "dato")));
        assertEquals(ClaveSolicitud.huella(solicitud(1, null)), ClaveSolicitud.huella(solicitud(1, "")));
        assertEquals(64, ClaveSolicitud.huella(solicitud(1, "dato")).length());
    }

    @Test void datosDiferentesProducenOtraHuella() {
        assertNotEquals(ClaveSolicitud.huella(solicitud(1, "dato")), ClaveSolicitud.huella(solicitud(2, "dato")));
    }
}
