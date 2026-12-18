package com.example.resilient_api.domain.model;

import java.util.List;

public record BootcampReport(
        String bootcampId,
        String nombre,
        String descripcion,
        Object fechaLanzamiento,
        Object duracion,
        List<Capacity> capacidades,
        List<EnrolledPerson> personasInscritas
) {
    public BootcampReport {
        capacidades = List.copyOf(capacidades);
        personasInscritas = List.copyOf(personasInscritas);
    }

    public static BootcampReport create(
            String bootcampId,
            String nombre,
            String descripcion,
            Object fechaLanzamiento,
            Object duracion,
            List<Capacity> capacidades
    ) {
        return new BootcampReport(bootcampId, nombre, descripcion, fechaLanzamiento,
                duracion, capacidades, List.of());
    }

    public int cantidadCapacidades() {
        return capacidades.size();
    }

    public int cantidadTecnologias() {
        return (int) capacidades.stream()
                .flatMap(capacity -> capacity.tecnologias().stream())
                .map(Technology::id)
                .distinct()
                .count();
    }

    public int cantidadInscritos() {
        return personasInscritas.size();
    }

    public record Capacity(String id, String nombre, List<Technology> tecnologias) {
        public Capacity {
            tecnologias = List.copyOf(tecnologias);
        }
    }

    public record Technology(String id, String nombre) {
    }

    public record EnrolledPerson(String personaId, String nombre, String correo) {
    }
}
