package pe.edu.upeu.agrosierrapantoja.servicio;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.agrosierrapantoja.repositorio.UsuarioRepository;
import pe.edu.upeu.agrosierrapantoja.seguridad.JwtService;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;

@Service
@Transactional(readOnly = true)
public class SesionService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder contrasenas;
    private final JwtService jwt;
    private final String hashInexistente;

    public SesionService(UsuarioRepository usuarios, PasswordEncoder contrasenas, JwtService jwt) {
        this.usuarios = usuarios;
        this.contrasenas = contrasenas;
        this.jwt = jwt;
        this.hashInexistente = contrasenas.encode("usuario-inexistente");
    }

    public SesionRespuesta ingresar(LoginSolicitud solicitud) {
        var encontrado = usuarios.findByUsuario(solicitud.usuario());
        String hash = encontrado.map(u -> u.getContrasena()).orElse(hashInexistente);
        boolean coincide = contrasenas.matches(solicitud.contrasena(), hash);
        if (encontrado.isEmpty() || !coincide) throw new BadCredentialsException("Credenciales incorrectas");
        var usuario = encontrado.get();
        return new SesionRespuesta(jwt.generar(usuario), usuario.getUsuario(),
                usuario.getRol().getNombre(), usuario.getRol().getPrivilegios());
    }

    public UsuarioRespuesta actual(Long id) {
        return UsuarioRespuesta.desde(usuarios.findById(id)
                .orElseThrow(() -> new BadCredentialsException("Usuario no disponible")));
    }
}
