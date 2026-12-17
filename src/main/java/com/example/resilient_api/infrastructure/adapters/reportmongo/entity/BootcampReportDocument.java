package com.example.resilient_api.infrastructure.adapters.reportmongo.entity;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoId;

import java.util.List;

@Document(collection = "reportes_bootcamp")
public record BootcampReportDocument(
        @MongoId String id,
        @Indexed(unique = true) String bootcampId,
        String nombre,
        String descripcion,
        Object fechaLanzamiento,
        Object duracion,
        List<Capacity> capacidades,
        int cantidadCapacidades,
        int cantidadTecnologias,
        int cantidadInscritos,
        List<EnrolledPerson> personasInscritas
) {
    public record Capacity(String id, String nombre, List<Technology> tecnologias) {
    }

    public record Technology(String id, String nombre) {
    }

    public record EnrolledPerson(String personaId, String nombre, String correo) {
    }
}
