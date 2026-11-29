package pe.edu.upeu.agrosierrapantoja.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.agrosierrapantoja.dominio.SolicitudLabor;
import java.util.Optional;

public interface SolicitudLaborRepository extends JpaRepository<SolicitudLabor, Long> {
    Optional<SolicitudLabor> findByUsuarioIdAndClave(Long usuarioId, String clave);
}
