package com.example.resilient_api.infrastructure.entrypoints.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Reporte de un bootcamp empatado en el máximo de inscripciones.")
public record BootcampReportResponse(
        String bootcampId,
        String nombre,
        String descripcion,
        @Schema(description = "Fecha de lanzamiento en el formato recibido de ms-bootcamp.")
        Object fechaLanzamiento,
        @Schema(description = "Duración en la unidad recibida de ms-bootcamp.")
        Object duracion,
        int cantidadCapacidades,
        @Schema(description = "Cantidad de tecnologías únicas por ID.")
        int cantidadTecnologias,
        int cantidadInscritos,
        List<CapacityResponse> capacidades,
        List<EnrolledPersonResponse> personasInscritas
) {
    public record CapacityResponse(String id, String nombre, List<TechnologyResponse> tecnologias) {
    }

    public record TechnologyResponse(String id, String nombre) {
    }

    public record EnrolledPersonResponse(String nombre, String correo) {
    }
}
