package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.ROLE_HEADER;
import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = ResilientApiApplication.class,
        properties = "spring.data.mongodb.auto-index-creation=false"
)
@AutoConfigureWebTestClient(timeout = "PT15S")
class ResilientApiApplicationTests {

    private static final String RANKING_PATH = "/reportes/bootcamps/mayor-inscripcion";

    @MockBean
    private BootcampReportRepositoryPort bootcampReportRepositoryPort;

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void contextLoads() {
    }

    @Test
    void reportsOpenApiContractForAllIngestionEndpoints() {
        webTestClient.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['/reportes/bootcamps'].post").exists()
                .jsonPath("$.paths['/reportes/bootcamps/{bootcampId}/inscripciones'].post").exists()
                .jsonPath("$.paths['/reportes/bootcamps/{bootcampId}'].delete").exists()
                .jsonPath("$.paths['/reportes/bootcamps/{bootcampId}/inscripciones'].post.responses['404']").exists()
                .jsonPath("$.paths['/reportes/bootcamps'].post.requestBody.content['application/json'].schema['$ref']").exists()
                .jsonPath("$.paths['/reportes/bootcamps'].post.responses['400'].content['application/json'].schema['$ref']").exists()
                .jsonPath("$.components.schemas.BootcampReportRequest.properties.bootcampId").exists()
                .jsonPath("$.components.schemas.ReportErrorResponse.properties.errors").exists();

        var swaggerRedirect = webTestClient.get()
                .uri("/swagger-ui.html")
                .exchange()
                .expectStatus().is3xxRedirection()
                .returnResult(Void.class);
        var swaggerUiLocation = swaggerRedirect.getResponseHeaders().getLocation();
        assertNotNull(swaggerUiLocation);
        webTestClient.get()
                .uri(swaggerUiLocation)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void documentsTheRankingResponseAndHeaderWithoutAnAuthenticationScheme() {
        String operation = "$.paths['" + RANKING_PATH + "'].get";
        String responses = operation + ".responses";
        String schema = ".content['application/json'].schema";

        webTestClient.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath(operation + ".parameters[0].name").isEqualTo("X-Role")
                .jsonPath(operation + ".parameters[0].in").isEqualTo("header")
                .jsonPath(operation + ".parameters[0].required").isEqualTo(true)
                .jsonPath(operation + ".parameters[0].schema.enum[0]").isEqualTo("ADMIN")
                .jsonPath(operation + ".security[0]").doesNotExist()
                .jsonPath(responses + "['200']" + schema + ".type").isEqualTo("array")
                .jsonPath(responses + "['200']" + schema + ".minItems").isEqualTo(1)
                .jsonPath(responses + "['200']" + schema + ".items['$ref']")
                .isEqualTo("#/components/schemas/BootcampReportResponse")
                .jsonPath(responses + "['403']" + schema + "['$ref']").isEqualTo("#/components/schemas/ReportErrorResponse")
                .jsonPath(responses + "['404']" + schema + "['$ref']").isEqualTo("#/components/schemas/ReportErrorResponse")
                .jsonPath(responses + "['500']" + schema + "['$ref']").isEqualTo("#/components/schemas/ReportErrorResponse")
                .jsonPath("$.components.schemas.BootcampReportResponse.properties.capacidades.items['$ref']")
                .isEqualTo("#/components/schemas/CapacityResponse")
                .jsonPath("$.components.schemas.CapacityResponse.properties.tecnologias.items['$ref']")
                .isEqualTo("#/components/schemas/TechnologyResponse")
                .jsonPath("$.components.schemas.TechnologyResponse.properties.id").exists()
                .jsonPath("$.components.schemas.BootcampReportResponse.properties.personasInscritas.items['$ref']")
                .isEqualTo("#/components/schemas/EnrolledPersonResponse")
                .jsonPath("$.components.schemas.EnrolledPersonResponse.properties.nombre").exists()
                .jsonPath("$.components.schemas.EnrolledPersonResponse.properties.correo").exists()
                .jsonPath("$.components.schemas.EnrolledPersonResponse.properties.personaId").doesNotExist();

        webTestClient.get().uri("/v3/api-docs/swagger-config").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.url").isEqualTo("/v3/api-docs");
    }

    @ParameterizedTest
    @MethodSource("invalidRoles")
    void rejectsInvalidRolesWithoutReadingMongo(List<String> roles) {
        webTestClient.get().uri(RANKING_PATH)
                .headers(headers -> roles.forEach(role -> headers.add(ROLE_HEADER, role)))
                .header(X_MESSAGE_ID, "ranking-forbidden")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("403")
                .jsonPath("$.message").isEqualTo(TechnicalMessage.REPORT_ACCESS_FORBIDDEN.getMessage())
                .jsonPath("$.identifier").isEqualTo("ranking-forbidden")
                .jsonPath("$.errors[0].param").isEqualTo("X-Role");

        verifyNoInteractions(bootcampReportRepositoryPort);
    }

    private static Stream<List<String>> invalidRoles() {
        return Stream.of(List.of(), List.of("USER"), List.of("admin"), List.of("ADMIN", "USER"));
    }

    @Test
    void doesNotExposeMongoErrorsFromRanking() {
        when(bootcampReportRepositoryPort.findWithMostEnrollments())
                .thenReturn(Flux.error(new IllegalStateException("private diagnostic detail")));

        webTestClient.get().uri(RANKING_PATH)
                .header(ROLE_HEADER, "ADMIN")
                .exchange()
                .expectStatus().isEqualTo(500)
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(String.class)
                .value(not(containsString("private diagnostic detail")))
                .value(containsString(TechnicalMessage.INTERNAL_ERROR.getMessage()));
    }

    @Test
    void registersBootcampAndCalculatesUniqueTechnologyCount() {
        when(bootcampReportRepositoryPort.saveIfAbsent(any())).thenReturn(Mono.empty());

        var result = webTestClient.post()
                .uri("/reportes/bootcamps")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "bootcampId": "bootcamp-1",
                          "nombre": "Java",
                          "descripcion": "Description",
                          "fechaLanzamiento": "2026-01-01",
                          "duracion": 30,
                          "capacidades": [
                            {"id": "capacity-1", "nombre": "Backend", "tecnologias": [
                              {"id": "tech-1", "nombre": "Java"}
                            ]},
                            {"id": "capacity-2", "nombre": "Persistence", "tecnologias": [
                              {"id": "tech-1", "nombre": "Java"},
                              {"id": "tech-2", "nombre": "MongoDB"}
                            ]}
                          ]
                        }
                        """)
                .exchange()
                .expectBody()
                .returnResult();
        String responseBody = result.getResponseBody() == null
                ? ""
                : new String(result.getResponseBody(), StandardCharsets.UTF_8);
        assertEquals(201, result.getStatus().value(), responseBody);

        verify(bootcampReportRepositoryPort).saveIfAbsent(org.mockito.ArgumentMatchers.argThat(report ->
                report.cantidadCapacidades() == 2
                        && report.cantidadTecnologias() == 2
                        && report.cantidadInscritos() == 0
                        && report.personasInscritas().isEmpty()
        ));
    }

    @Test
    void rejectsBootcampRequestsWithMissingRequiredFields() {
        webTestClient.post()
                .uri("/reportes/bootcamps")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody().jsonPath("$.errors[0].code").exists();
    }

    @Test
    void rejectsNullNestedItemsAsBadRequestRatherThanInternalError() {
        webTestClient.post()
                .uri("/reportes/bootcamps")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"bootcampId":"b1","nombre":"Java","fechaLanzamiento":"2027-01-01","duracion":30,
                         "capacidades":[{"id":"c1","nombre":"Backend","tecnologias":[null]}]}
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors[0].code").exists();
    }

    @Test
    void rejectsUnsupportedContentTypeWithDocumentedErrorBody() {
        webTestClient.post()
                .uri("/reportes/bootcamps")
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("not json")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody().jsonPath("$.errors[0].code").isEqualTo("415");
    }

    @Test
    void preservesBusinessErrorBodyAndRequestIdentifier() {
        var error = TechnicalMessage.BOOTCAMP_REPORT_NOT_FOUND;
        when(bootcampReportRepositoryPort.addEnrollmentIfAbsent(any(), any()))
                .thenReturn(Mono.error(new BusinessException(error)));

        webTestClient.post()
                .uri("/reportes/bootcamps/missing/inscripciones")
                .header(X_MESSAGE_ID, "request-123")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"personaId":"p1","nombre":"Ana","correo":"ana@example.com"}
                        """)
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("404")
                .jsonPath("$.message").isEqualTo(error.getMessage())
                .jsonPath("$.identifier").isEqualTo("request-123")
                .jsonPath("$.date").isNotEmpty()
                .jsonPath("$.errors[0].code").isEqualTo("404")
                .jsonPath("$.errors[0].message").isEqualTo(error.getMessage())
                .jsonPath("$.errors[0].param").isEqualTo("bootcampId");
    }

    @Test
    void doesNotExposeInternalExceptionDetails() {
        when(bootcampReportRepositoryPort.deleteByBootcampId("failed"))
                .thenReturn(Mono.error(new IllegalStateException("private diagnostic detail")));

        webTestClient.delete()
                .uri("/reportes/bootcamps/failed")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(String.class)
                .value(not(containsString("private diagnostic detail")))
                .value(containsString(TechnicalMessage.INTERNAL_ERROR.getMessage()));
    }

    @Test
    void preservesJsonForUnknownRoutes() {
        webTestClient.get()
                .uri("/missing-route")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.errors[0].code").isEqualTo("404")
                .jsonPath("$.message").isEqualTo(TechnicalMessage.RESOURCE_NOT_FOUND.getMessage());
    }
}
