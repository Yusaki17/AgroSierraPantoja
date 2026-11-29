package pe.edu.upeu.agrosierrapantoja.servicio;

import pe.edu.upeu.agrosierrapantoja.dominio.error.ParametrosInvalidos;
import pe.edu.upeu.agrosierrapantoja.web.dto.LaborSolicitud;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

public final class ClaveSolicitud {
    private ClaveSolicitud() {}

    public static void validar(String clave) {
        if (clave != null && !clave.matches("[A-Za-z0-9_-]{1,100}")) {
            throw new ParametrosInvalidos(Map.of("claveSolicitud", "La clave admite de 1 a 100 letras, números, guiones o guiones bajos"));
        }
    }

    public static String huella(LaborSolicitud solicitud) {
        String observacion = solicitud.observacion() == null ? "" : solicitud.observacion().trim();
        String contenido = solicitud.loteId() + "\n" + solicitud.tipo() + "\n" + solicitud.fecha()
                + "\n" + solicitud.cantidad() + "\n" + observacion;
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(contenido.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("No se pudo inicializar SHA-256", ex);
        }
    }
}
