package pe.edu.upeu.agrosierrapantoja.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pe.edu.upeu.agrosierrapantoja.web.dto.ErrorRespuesta;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;

@Component
public class ErrorSeguridad {
    private final ObjectMapper mapper;
    public ErrorSeguridad(ObjectMapper mapper) { this.mapper = mapper; }

    public void escribir(HttpServletRequest solicitud, HttpServletResponse respuesta,
                         HttpStatus estado, String mensaje) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType("application/json");
        respuesta.setCharacterEncoding("UTF-8");
        mapper.writeValue(respuesta.getWriter(), ErrorRespuesta.crear(estado,
                mensaje, solicitud.getRequestURI(), Map.of()));
    }
}
