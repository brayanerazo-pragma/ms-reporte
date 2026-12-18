package com.example.resilient_api.infrastructure.entrypoints.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Persona inscrita en el bootcamp.")
public record EnrollmentRequest(
        @NotBlank
        @Schema(example = "persona-456")
        String personaId,
        @NotBlank
        @Schema(example = "Ana Pérez")
        String nombre,
        @NotBlank
        @Schema(example = "ana@example.com")
        String correo
) {
}
