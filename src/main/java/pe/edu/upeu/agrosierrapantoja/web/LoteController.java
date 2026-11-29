package pe.edu.upeu.agrosierrapantoja.web;

import org.springframework.web.bind.annotation.*;
import pe.edu.upeu.agrosierrapantoja.servicio.LoteService;
import pe.edu.upeu.agrosierrapantoja.web.dto.*;

@RestController
@RequestMapping("/api/v1/lotes")
public class LoteController {
    private final LoteService lotes;
    public LoteController(LoteService lotes) { this.lotes = lotes; }

    @GetMapping
    public PaginaRespuesta<LoteRespuesta> listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio, @RequestParam(required = false) String valle,
            @RequestParam(required = false) Boolean campaniaCerrada) {
        return lotes.listar(pagina, tamanio, valle, campaniaCerrada);
    }

    @GetMapping("/{id}")
    public LoteRespuesta detalle(@PathVariable Long id) { return lotes.detalle(id); }

    @PostMapping("/{id}/cerrar-campania")
    public LoteRespuesta cerrarCampania(@PathVariable Long id) { return lotes.cerrarCampania(id); }

}
