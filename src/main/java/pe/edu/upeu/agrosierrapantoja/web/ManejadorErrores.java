package pe.edu.upeu.agrosierrapantoja.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import pe.edu.upeu.agrosierrapantoja.web.dto.ErrorRespuesta;
import pe.edu.upeu.agrosierrapantoja.dominio.error.SinPermiso;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ConflictoNegocio;
import pe.edu.upeu.agrosierrapantoja.dominio.error.ParametrosInvalidos;
import pe.edu.upeu.agrosierrapantoja.dominio.error.RecursoNoEncontrado;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ManejadorErrores {
    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ErrorRespuesta> credenciales(BadCredentialsException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas", req, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorRespuesta> validar(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> campos.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return respuesta(HttpStatus.BAD_REQUEST, "Datos inválidos", req, campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorRespuesta> formato(HttpMessageNotReadableException ex, HttpServletRequest req) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof tools.jackson.core.JacksonException json) {
                for (var referencia : json.getPath()) {
                    if (referencia.getPropertyName() != null) {
                        return respuesta(HttpStatus.BAD_REQUEST, "Un campo tiene un formato inválido", req,
                                Map.of(referencia.getPropertyName(), "El valor no tiene el formato esperado"));
                    }
                }
            }
        }
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo debe contener un JSON válido", req, Map.of());
    }

    @ExceptionHandler(RecursoNoEncontrado.class)
    ResponseEntity<ErrorRespuesta> noEncontrado(RecursoNoEncontrado ex, HttpServletRequest req) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ResponseEntity<ErrorRespuesta> integridad(org.springframework.dao.DataIntegrityViolationException ex, HttpServletRequest req) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof org.hibernate.exception.ConstraintViolationException restriccion &&
                    "uk_solicitud_labor".equals(restriccion.getConstraintName())) {
                return respuesta(HttpStatus.CONFLICT, "La clave de solicitud ya está en uso; reenvía los mismos datos", req, Map.of());
            }
        }
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la información", req, Map.of());
    }

    @ExceptionHandler(SinPermiso.class)
    ResponseEntity<ErrorRespuesta> sinPermiso(SinPermiso ex, HttpServletRequest req) {
        return respuesta(HttpStatus.FORBIDDEN, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(ConflictoNegocio.class)
    ResponseEntity<ErrorRespuesta> conflicto(ConflictoNegocio ex, HttpServletRequest req) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(ParametrosInvalidos.class)
    ResponseEntity<ErrorRespuesta> parametros(ParametrosInvalidos ex, HttpServletRequest req) {
        return respuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), req, ex.getCampos());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorRespuesta> tipoParametro(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.BAD_REQUEST, "Parámetro con formato inválido", req,
                Map.of(ex.getName(), "El valor no tiene el tipo esperado"));
    }

    private ResponseEntity<ErrorRespuesta> respuesta(HttpStatus estado, String mensaje,
                                                    HttpServletRequest req, Map<String, String> campos) {
        return ResponseEntity.status(estado).body(ErrorRespuesta.crear(estado, mensaje, req.getRequestURI(), campos));
    }
}
