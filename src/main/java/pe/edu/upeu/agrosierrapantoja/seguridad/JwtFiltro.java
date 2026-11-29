package pe.edu.upeu.agrosierrapantoja.seguridad;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.edu.upeu.agrosierrapantoja.repositorio.UsuarioRepository;
import java.io.IOException;

@Component
public class JwtFiltro extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UsuarioRepository usuarios;
    private final ErrorSeguridad errores;

    public JwtFiltro(JwtService jwt, UsuarioRepository usuarios, ErrorSeguridad errores) {
        this.jwt = jwt;
        this.usuarios = usuarios;
        this.errores = errores;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest solicitud) {
        return solicitud.getServletPath().equals("/api/v1/auth/login");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String cabecera = solicitud.getHeader("Authorization");
        if (cabecera != null) {
            try {
                if (!cabecera.startsWith("Bearer ")) throw new IllegalArgumentException();
                Long id = Long.valueOf(jwt.validar(cabecera.substring(7)).getSubject());
                var usuario = usuarios.findById(id).orElseThrow(IllegalArgumentException::new);
                // Consultar privilegios actuales permite aplicar cambios de permisos sin esperar una hora.
                var permisos = usuario.getRol().getPrivilegios().stream()
                        .map(SimpleGrantedAuthority::new).toList();
                var autenticacion = new UsernamePasswordAuthenticationToken(id, null, permisos);
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
                errores.escribir(solicitud, respuesta, HttpStatus.UNAUTHORIZED, "Token inválido o vencido");
                return;
            }
        }
        cadena.doFilter(solicitud, respuesta);
    }
}
