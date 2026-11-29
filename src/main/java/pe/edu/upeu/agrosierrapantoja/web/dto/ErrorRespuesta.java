package pe.edu.upeu.agrosierrapantoja.web.dto;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.http.HttpStatus;

public record ErrorRespuesta(LocalDateTime timestamp, int status, String error,
                             String message, String path, Map<String, String> validationErrors) {
    public static ErrorRespuesta crear(HttpStatus estado, String mensaje, String ruta,
                                       Map<String, String> validaciones) {
        return new ErrorRespuesta(LocalDateTime.now(), estado.value(), estado.getReasonPhrase(),
                mensaje, ruta, validaciones);
    }
}
