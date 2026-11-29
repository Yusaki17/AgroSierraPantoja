package pe.edu.upeu.agrosierrapantoja.web.dto;

import jakarta.validation.constraints.*;
import pe.edu.upeu.agrosierrapantoja.dominio.TipoLabor;
import java.time.LocalDate;

public record LaborSolicitud(
        @NotNull(message = "Selecciona un lote") @Positive(message = "El lote debe tener un identificador positivo") Long loteId,
        @NotNull(message = "Selecciona el tipo de labor") TipoLabor tipo,
        @NotNull(message = "Indica la fecha de la labor") LocalDate fecha,
        @NotNull(message = "Indica la cantidad") @Positive(message = "La cantidad debe ser mayor que cero") Double cantidad,
        @Size(max = 2000, message = "La observación admite hasta 2000 caracteres") String observacion) {}
