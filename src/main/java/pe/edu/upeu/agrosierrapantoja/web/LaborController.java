package pe.edu.upeu.agrosierrapantoja.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pe.edu.upeu.agrosierrapantoja.servicio.LaborService;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;

@RestController
@RequestMapping("/api/v1")
public class LaborController {
    private final LaborService labores;
    public LaborController(LaborService labores) { this.labores = labores; }

    @GetMapping("/lotes/{loteId}/labores")
    public PaginaRespuesta<LaborRespuesta> listar(@PathVariable Long loteId,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanio) {
        return labores.listar(loteId, pagina, tamanio);
    }

    @PostMapping("/labores")
    public ResponseEntity<LaborRespuesta> registrar(@Valid @RequestBody LaborSolicitud solicitud,
            @RequestHeader(value = "Idempotency-Key", required = false) String clave, Authentication autenticacion) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(labores.registrar(solicitud, (Long) autenticacion.getPrincipal(), clave));
    }

    @PutMapping("/labores/{id}")
    public LaborRespuesta corregir(@PathVariable Long id, @Valid @RequestBody LaborCorreccionSolicitud solicitud,
                                  Authentication autenticacion) {
        return labores.corregir(id, solicitud, (Long) autenticacion.getPrincipal());
    }

    @DeleteMapping("/labores/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        labores.eliminar(id);
        return ResponseEntity.noContent().build();
    }

}
