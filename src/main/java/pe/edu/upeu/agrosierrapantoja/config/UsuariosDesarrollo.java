package pe.edu.upeu.agrosierrapantoja.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.dominio.Usuario;
import pe.edu.upeu.agrosierrapantoja.repositorio.RolRepository;
import pe.edu.upeu.agrosierrapantoja.repositorio.UsuarioRepository;
import java.util.Map;

@Component
@Order(1)
@ConditionalOnProperty(name = "app.usuarios-prueba", havingValue = "true")
public class UsuariosDesarrollo implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder contrasenas;

    public UsuariosDesarrollo(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder contrasenas) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.contrasenas = contrasenas;
    }

    @Override @Transactional
    public void run(ApplicationArguments argumentos) {
        Map.of("tecnico1", "TECNICO", "jefe1", "JEFE_CAMPO", "admin", "ADMINISTRADOR")
                .forEach((nombre, rol) -> {
                    if (usuarios.findByUsuario(nombre).isEmpty()) {
                        usuarios.save(new Usuario(nombre, contrasenas.encode("Agro2026*"), roles.findById(rol).orElseThrow()));
                    }
                });
    }
}
