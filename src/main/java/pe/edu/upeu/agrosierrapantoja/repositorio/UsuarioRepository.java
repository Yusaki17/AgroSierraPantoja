package pe.edu.upeu.agrosierrapantoja.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.agrosierrapantoja.dominio.Usuario;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsuario(String usuario);
}
