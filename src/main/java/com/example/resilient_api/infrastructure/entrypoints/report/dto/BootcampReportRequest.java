package com.example.resilient_api.infrastructure.entrypoints.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Bootcamp y capacidades con sus tecnologías para generar su reporte.")
public record BootcampReportRequest(
        @NotBlank
        @Schema(description = "Identificador único del bootcamp.", example = "bootcamp-123")
        String bootcampId,
        @NotBlank
        @Schema(description = "Nombre del bootcamp.", example = "Java avanzado")
        String nombre,
        @Schema(description = "Descripción del bootcamp.")
        String descripcion,
        @NotNull
        @Schema(description = "Fecha de lanzamiento en el formato acordado por ms-bootcamp.")
        Object fechaLanzamiento,
        @NotNull
        @Schema(description = "Duración en la unidad acordada por ms-bootcamp.")
        Object duracion,
        @NotNull
        @Size(min = 1, max = 4)
        @Schema(description = "Entre una y cuatro capacidades asociadas.")
        List<@NotNull @Valid CapacityRequest> capacidades
) {
    public record CapacityRequest(
            @NotBlank String id,
            @NotBlank String nombre,
            @NotNull List<@NotNull @Valid TechnologyRequest> tecnologias
    ) {
    }

    public record TechnologyRequest(
            @NotBlank String id,
            @NotBlank String nombre
    ) {
    }
}
