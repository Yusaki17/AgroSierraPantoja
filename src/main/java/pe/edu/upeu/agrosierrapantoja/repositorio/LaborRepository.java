package pe.edu.upeu.agrosierrapantoja.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.agrosierrapantoja.dominio.Labor;

public interface LaborRepository extends JpaRepository<Labor, Long> {
    @EntityGraph(attributePaths = "responsable")
    Page<Labor> findByLoteId(Long loteId, Pageable pagina);
}
