package pe.edu.upeu.agrosierrapantoja.repositorio;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.agrosierrapantoja.dominio.Labor;
import pe.edu.upeu.agrosierrapantoja.dominio.TipoLabor;

public interface LaborRepository extends JpaRepository<Labor, Long> {
    boolean existsByLoteIdAndTipo(Long loteId, TipoLabor tipo);

    @Query("select labor.lote.id from Labor labor where labor.id = :id")
    Optional<Long> buscarLoteId(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select labor from Labor labor where labor.id = :id")
    Optional<Labor> buscarParaActualizar(Long id);

    @EntityGraph(attributePaths = "responsable")
    Page<Labor> findByLoteId(Long loteId, Pageable pagina);
}
