package pe.edu.upeu.agrosierrapantoja.web;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pe.edu.upeu.agrosierrapantoja.servicio.SesionService;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;

@RestController
@RequestMapping("/api/v1")
public class SesionController {
    private final SesionService sesiones;
    public SesionController(SesionService sesiones) { this.sesiones = sesiones; }

    @PostMapping("/auth/login")
    public SesionRespuesta ingresar(@Valid @RequestBody LoginSolicitud solicitud) {
        return sesiones.ingresar(solicitud);
    }

    @GetMapping("/usuarios/me")
    public UsuarioRespuesta actual(Authentication autenticacion) {
        return sesiones.actual((Long) autenticacion.getPrincipal());
    }
}
