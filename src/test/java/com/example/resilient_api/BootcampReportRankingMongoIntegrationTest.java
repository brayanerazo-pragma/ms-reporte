package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;
import static org.hamcrest.Matchers.containsInAnyOrder;

@EnabledIfEnvironmentVariable(named = "REPORT_TEST_MONGODB_URI", matches = ".+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BootcampReportRankingMongoIntegrationTest {
    private static final String DATABASE = "ms_reporte_ranking_" + UUID.randomUUID().toString().replace("-", "");
    private static final String BOOTCAMPS = "/reportes/bootcamps";
    private static final String RANKING = BOOTCAMPS + "/mayor-inscripcion";

    @LocalServerPort
    private int port;

    private WebTestClient client;

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> System.getenv("REPORT_TEST_MONGODB_URI"));
        registry.add("spring.data.mongodb.database", () -> DATABASE);
    }

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(15)).build();
    }

    @AfterEach
    void removeFixtures() {
        for (String bootcampId : List.of("java", "web", "datos")) {
            client.delete().uri(BOOTCAMPS + "/{id}", bootcampId).exchange().expectStatus().isNoContent();
        }
    }

    @Test
    void returnsNotFoundWithTheCentralizedErrorWhenThereAreNoReports() {
        client.get().uri(RANKING)
                .header("X-Role", "ADMIN")
                .header(X_MESSAGE_ID, "ranking-empty")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("404")
                .jsonPath("$.message").isEqualTo(TechnicalMessage.NO_BOOTCAMP_REPORTS.getMessage())
                .jsonPath("$.identifier").isEqualTo("ranking-empty")
                .jsonPath("$.errors[0].code").isEqualTo("404");
    }

    @Test
    void ranksExistingReportsAndReturnsAllTiedWinnersAsEnrollmentsChange() {
        register("java", "Java");
        register("web", "Web");
        register("datos", "Datos");

        ranking().expectBody()
                .jsonPath("$[*].bootcampId").value(containsInAnyOrder("java", "web", "datos"))
                .jsonPath("$[0].cantidadInscritos").isEqualTo(0)
                .jsonPath("$[0].personasInscritas").isEmpty();

        enroll("java", "p1", "Ana", "ana@example.com");
        enroll("java", "p2", "Luis", "luis@example.com");
        enroll("web", "p1", "Ana", "ana@example.com");
        enroll("web", "p1", "Ana", "ana@example.com");

        ranking().expectBody().json("""
                [{
                  "bootcampId": "java",
                  "nombre": "Java",
                  "descripcion": "Formación",
                  "fechaLanzamiento": "2027-01-15",
                  "duracion": 30,
                  "cantidadCapacidades": 2,
                  "cantidadTecnologias": 2,
                  "cantidadInscritos": 2,
                  "capacidades": [
                    {"id": "c1", "nombre": "Backend", "tecnologias": [{"id": "t1", "nombre": "Java"}]},
                    {"id": "c2", "nombre": "Datos", "tecnologias": [
                      {"id": "t1", "nombre": "Java"}, {"id": "t2", "nombre": "MongoDB"}
                    ]}
                  ],
                  "personasInscritas": [
                    {"nombre": "Ana", "correo": "ana@example.com"},
                    {"nombre": "Luis", "correo": "luis@example.com"}
                  ]
                }]
                """, true);

        enroll("web", "p3", "Sara", "sara@example.com");

        ranking().expectBody()
                .jsonPath("$[*].bootcampId").value(containsInAnyOrder("java", "web"))
                .jsonPath("$[*].cantidadInscritos").value(containsInAnyOrder(2, 2));
    }

    private WebTestClient.ResponseSpec ranking() {
        return client.get().uri(RANKING).header("X-Role", "ADMIN")
                .exchange().expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
    }

    private void register(String bootcampId, String name) {
        client.post().uri(BOOTCAMPS).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "bootcampId": "%s", "nombre": "%s", "descripcion": "Formación",
                          "fechaLanzamiento": "2027-01-15", "duracion": 30,
                          "capacidades": [
                            {"id": "c1", "nombre": "Backend", "tecnologias": [{"id": "t1", "nombre": "Java"}]},
                            {"id": "c2", "nombre": "Datos", "tecnologias": [
                              {"id": "t1", "nombre": "Java"}, {"id": "t2", "nombre": "MongoDB"}
                            ]}
                          ]
                        }
                        """.formatted(bootcampId, name))
                .exchange().expectStatus().isCreated();
    }

    private void enroll(String bootcampId, String personId, String name, String email) {
        client.post().uri(BOOTCAMPS + "/{id}/inscripciones", bootcampId).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"personaId": "%s", "nombre": "%s", "correo": "%s"}
                        """.formatted(personId, name, email))
                .exchange().expectStatus().isOk();
    }
}
