package pe.edu.upeu.agrosierrapantoja.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.dominio.*;
import pe.edu.upeu.agrosierrapantoja.repositorio.*;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@Order(3)
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class LaboresDesarrollo implements ApplicationRunner {
    private final LaborRepository labores;
    private final LoteRepository lotes;
    private final UsuarioRepository usuarios;
    private final Clock reloj;

    public LaboresDesarrollo(LaborRepository labores, LoteRepository lotes, UsuarioRepository usuarios, Clock reloj) {
        this.labores = labores;
        this.lotes = lotes;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Override @Transactional
    public void run(ApplicationArguments argumentos) {
        if (labores.count() > 0) return;
        var tecnico = usuarios.findByUsuario("tecnico1");
        var jefe = usuarios.findByUsuario("jefe1");
        if (tecnico.isEmpty() || jefe.isEmpty()) return;
        var codigos = List.of("CH-001", "CH-002", "CH-003", "MO-001", "MO-002", "MO-003", "VI-001", "VI-002");
        for (String codigo : codigos) {
            var lote = lotes.findByCodigo(codigo).orElseThrow();
            boolean conCosecha = List.of("CH-001", "MO-001", "VI-001").contains(codigo);
            var tipos = lote.isCampaniaCerrada() ? List.of(TipoLabor.COSECHA)
                    : List.of(TipoLabor.RIEGO, TipoLabor.FUMIGACION, conCosecha ? TipoLabor.COSECHA : TipoLabor.RIEGO);
            for (int i = 0; i < tipos.size(); i++) {
                var fecha = LocalDate.now(reloj).minusDays(4 - i);
                var registrada = reloj.instant().minus(4 - i, ChronoUnit.DAYS);
                labores.save(new Labor(lote, tipos.get(i), fecha, i % 2 == 0 ? tecnico.get() : jefe.get(),
                        1.0, "Historial de demostración", registrada));
            }
        }
    }
}
