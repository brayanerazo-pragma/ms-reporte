package com.example.resilient_api.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BootcampReportTest {

    @Test
    void countsCapabilitiesAndDistinctTechnologiesAndStartsWithoutEnrollments() {
        BootcampReport report = BootcampReport.create(
                "bootcamp-1",
                "Java",
                "Description",
                "2026-01-01",
                30,
                List.of(
                        new BootcampReport.Capacity(
                                "capacity-1",
                                "Backend",
                                List.of(new BootcampReport.Technology("tech-1", "Java"))
                        ),
                        new BootcampReport.Capacity(
                                "capacity-2",
                                "Persistence",
                                List.of(
                                        new BootcampReport.Technology("tech-1", "Java"),
                                        new BootcampReport.Technology("tech-2", "MongoDB")
                                )
                        )
                )
        );

        assertEquals(2, report.cantidadCapacidades());
        assertEquals(2, report.cantidadTecnologias());
        assertEquals(0, report.cantidadInscritos());
        assertTrue(report.personasInscritas().isEmpty());
    }
}
