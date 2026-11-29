package pe.edu.upeu.agrosierrapantoja.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.edu.upeu.agrosierrapantoja.dominio.Usuario;
import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey clave;
    private final Clock reloj;

    public JwtService(@Value("${app.jwt.secret}") String secreto, Clock reloj) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto));
        this.reloj = reloj;
    }

    public String generar(Usuario usuario) {
        Instant ahora = reloj.instant();
        return Jwts.builder().subject(usuario.getId().toString())
                .claim("privilegios", usuario.getRol().getPrivilegios())
                .issuedAt(Date.from(ahora)).expiration(Date.from(ahora.plusSeconds(3600)))
                .signWith(clave).compact();
    }

    public Claims validar(String token) {
        return Jwts.parser().verifyWith(clave).clock(() -> Date.from(reloj.instant()))
                .build().parseSignedClaims(token).getPayload();
    }
}
