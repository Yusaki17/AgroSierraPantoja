package pe.edu.upeu.agrosierrapantoja.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.dominio.Lote;
import pe.edu.upeu.agrosierrapantoja.repositorio.LoteRepository;
import java.util.List;

@Component
@Order(2)
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class LotesDesarrollo implements ApplicationRunner {
    private final LoteRepository lotes;
    public LotesDesarrollo(LoteRepository lotes) { this.lotes = lotes; }

    @Override @Transactional
    public void run(ApplicationArguments argumentos) {
        var semilla = List.of(
                new Lote("CH-001", "El Molino", 2.5, "Maíz", "Chicama", false, 2.0),
                new Lote("CH-002", "Cañaveral", 4.0, "Caña de azúcar", "Chicama", false, 3.0),
                new Lote("CH-003", "La Loma", 1.8, "Palta", "Chicama", true, 1.5),
                new Lote("MO-001", "El Peñón", 3.2, "Maíz", "Moche", false, 2.0),
                new Lote("MO-002", "Las Palmeras", 2.0, "Palta", "Moche", false, 1.5),
                new Lote("MO-003", "La Esperanza", 5.0, "Arroz", "Moche", true, 2.5),
                new Lote("VI-001", "Los Álamos", 3.5, "Maíz", "Virú", false, 2.0),
                new Lote("VI-002", "Santa Rosa", 2.8, "Palta", "Virú", false, 1.5));
        semilla.stream().filter(lote -> !lotes.existsByCodigo(lote.getCodigo())).forEach(lotes::save);
    }
}
