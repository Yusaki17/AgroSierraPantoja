package pe.edu.upeu.agrosierrapantoja.web.dto;

import pe.edu.upeu.agrosierrapantoja.dominio.Usuario;
import java.util.Set;

public record UsuarioRespuesta(Long id, String usuario, String rol, Set<String> privilegios) {
    public static UsuarioRespuesta desde(Usuario usuario) {
        return new UsuarioRespuesta(usuario.getId(), usuario.getUsuario(),
                usuario.getRol().getNombre(), usuario.getRol().getPrivilegios());
    }
}
