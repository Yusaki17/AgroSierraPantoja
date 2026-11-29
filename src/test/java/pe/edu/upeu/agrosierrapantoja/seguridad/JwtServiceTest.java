package pe.edu.upeu.agrosierrapantoja.seguridad;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import pe.edu.upeu.agrosierrapantoja.dominio.Rol;
import pe.edu.upeu.agrosierrapantoja.dominio.Usuario;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {
    private final String clave = Base64.getEncoder().encodeToString(new byte[32]);
    private final Instant ahora = Instant.parse("2026-11-29T12:00:00Z");
    private final Clock reloj = Clock.fixed(ahora, ZoneOffset.UTC);

    private Usuario usuario() {
        var rol = org.springframework.beans.BeanUtils.instantiateClass(Rol.class);
        ReflectionTestUtils.setField(rol, "nombre", "TECNICO");
        ReflectionTestUtils.setField(rol, "privilegios", Set.of("LOTE_LEER", "LABOR_CREAR"));
        var usuario = new Usuario("tecnico1", "hash-de-prueba", rol);
        ReflectionTestUtils.setField(usuario, "id", 7L);
        return usuario;
    }

    @Test void incluyeIdPrivilegiosYUnaHoraDeVigencia() {
        var jwt = new JwtService(clave, reloj);
        var datos = jwt.validar(jwt.generar(usuario()));
        assertEquals("7", datos.getSubject());
        assertEquals(3600, datos.getExpiration().toInstant().getEpochSecond()
                - datos.getIssuedAt().toInstant().getEpochSecond());
        assertTrue(datos.get("privilegios", java.util.List.class).contains("LABOR_CREAR"));
        assertNull(datos.get("contrasena"));
    }

    @Test void rechazaTokenVencido() {
        String token = new JwtService(clave, reloj).generar(usuario());
        var vencido = new JwtService(clave, Clock.fixed(ahora.plusSeconds(3601), ZoneOffset.UTC));
        assertThrows(ExpiredJwtException.class, () -> vencido.validar(token));
    }

    @Test void rechazaFirmaAlterada() {
        var jwt = new JwtService(clave, reloj);
        String token = jwt.generar(usuario());
        int posicion = token.lastIndexOf('.') + 1;
        String alterado = token.substring(0, posicion)
                + (token.charAt(posicion) == 'A' ? "B" : "A") + token.substring(posicion + 1);
        assertThrows(JwtException.class, () -> jwt.validar(alterado));
    }

    @Test void rechazaClaveDeOtraAplicacion() {
        String token = new JwtService(clave, reloj).generar(usuario());
        byte[] otraClave = new byte[32];
        java.util.Arrays.fill(otraClave, (byte) 8);
        var otro = new JwtService(Base64.getEncoder().encodeToString(otraClave), reloj);
        assertThrows(JwtException.class, () -> otro.validar(token));
    }
}
