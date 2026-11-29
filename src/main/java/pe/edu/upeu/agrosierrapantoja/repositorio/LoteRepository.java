package pe.edu.upeu.agrosierrapantoja.repositorio;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pe.edu.upeu.agrosierrapantoja.dominio.Lote;

public interface LoteRepository extends JpaRepository<Lote, Long>, JpaSpecificationExecutor<Lote> {
    boolean existsByCodigo(String codigo);
    Optional<Lote> findByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lote from Lote lote where lote.id = :id")
    Optional<Lote> buscarParaActualizar(Long id);
}
