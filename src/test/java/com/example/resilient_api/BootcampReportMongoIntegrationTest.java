package com.example.resilient_api;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "REPORT_TEST_MONGODB_URI", matches = ".+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BootcampReportMongoIntegrationTest {
    private static final String COLLECTION = "reportes_bootcamp";
    private static final String BASE_PATH = "/reportes/bootcamps";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    @Autowired
    private ReactiveMongoTemplate mongo;

    @LocalServerPort
    private int port;

    private WebClient client;

    @DynamicPropertySource
    static void mongoUri(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> System.getenv("REPORT_TEST_MONGODB_URI"));
    }

    @BeforeEach
    void setUp() {
        client = WebClient.create("http://localhost:" + port);
    }

    @Test
    void persistsCompleteReportAndProcessesConcurrentRetriesWithoutDuplicates() {
        String id = UUID.randomUUID().toString();
        String path = BASE_PATH + "/" + id;
        Query reportQuery = Query.query(Criteria.where("bootcampId").is(id));
        String report = """
                {
                  "bootcampId": "%s", "nombre": "Java", "descripcion": "Formación",
                  "fechaLanzamiento": "2027-01-15", "duracion": 30,
                  "capacidades": [
                    {"id": "c1", "nombre": "Backend", "tecnologias": [{"id": "t1", "nombre": "Java"}]},
                    {"id": "c2", "nombre": "Datos", "tecnologias": [
                      {"id": "t1", "nombre": "Java"}, {"id": "t2", "nombre": "MongoDB"}
                    ]}
                  ]
                }
                """.formatted(id);

        assertThat(repeatPosts(BASE_PATH, List.of(report, report, report, report))).containsOnly(201);
        assertThat(status(HttpMethod.POST, BASE_PATH, report.replace("Formación", "Otro")).block(TIMEOUT))
                .isEqualTo(201);
        var documents = mongo.find(reportQuery, Document.class, COLLECTION).collectList().block(TIMEOUT);
        assertThat(documents).singleElement().satisfies(saved -> {
            assertThat(saved).containsEntry("bootcampId", id).containsEntry("nombre", "Java")
                    .containsEntry("descripcion", "Formación").containsEntry("fechaLanzamiento", "2027-01-15")
                    .containsEntry("duracion", 30).containsEntry("cantidadCapacidades", 2)
                    .containsEntry("cantidadTecnologias", 2).containsEntry("cantidadInscritos", 0);
            assertThat(saved.getList("personasInscritas", Document.class)).isEmpty();
            assertThat(saved.getList("capacidades", Document.class)).satisfiesExactly(
                    capacity -> assertCapacity(capacity, "c1", "Backend", technology("t1", "Java")),
                    capacity -> assertCapacity(capacity, "c2", "Datos", technology("t1", "Java"),
                            technology("t2", "MongoDB")));
        });

        var enrollments = IntStream.range(0, 12).mapToObj(index -> """
                {"personaId":"p%s","nombre":"Ana","correo":"ana@example.com"}
                """.formatted(index % 3)).toList();
        assertThat(repeatPosts(path + "/inscripciones", enrollments)).containsOnly(200);
        Document updated = mongo.findOne(reportQuery, Document.class, COLLECTION).block(TIMEOUT);
        assertThat(updated).isNotNull().containsEntry("cantidadInscritos", 3);
        assertThat(updated.getList("personasInscritas", Document.class))
                .allSatisfy(person -> assertThat(person).containsEntry("nombre", "Ana")
                        .containsEntry("correo", "ana@example.com"))
                .extracting(person -> person.getString("personaId"))
                .containsExactlyInAnyOrder("p0", "p1", "p2");

        assertThat(status(HttpMethod.DELETE, path, null).block(TIMEOUT)).isEqualTo(204);
        assertThat(status(HttpMethod.DELETE, path, null).block(TIMEOUT)).isEqualTo(204);
        assertThat(mongo.exists(reportQuery, COLLECTION).block(TIMEOUT)).isFalse();
        assertThat(status(HttpMethod.POST, path + "/inscripciones", enrollments.get(0)).block(TIMEOUT))
                .isEqualTo(404);
    }

    private static void assertCapacity(Document capacity, String id, String name, Document... technologies) {
        assertThat(capacity).containsEntry("_id", id).containsEntry("nombre", name);
        assertThat(capacity.getList("tecnologias", Document.class)).containsExactly(technologies);
    }

    private static Document technology(String id, String name) {
        return new Document("_id", id).append("nombre", name);
    }

    private List<Integer> repeatPosts(String path, List<String> bodies) {
        return Flux.fromIterable(bodies).flatMap(body -> status(HttpMethod.POST, path, body))
                .collectList().block(TIMEOUT);
    }

    private Mono<Integer> status(HttpMethod method, String path, String body) {
        var request = client.method(method).uri(path);
        var spec = body == null ? request : request.contentType(MediaType.APPLICATION_JSON).bodyValue(body);
        return spec.exchangeToMono(response -> Mono.just(response.statusCode().value()));
    }
}
