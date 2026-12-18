package com.example.resilient_api.infrastructure.entrypoints.config;

import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportRequest;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportResponse;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.EnrollmentRequest;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.ReportErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static com.example.resilient_api.infrastructure.entrypoints.RouterRest.BOOTCAMP;
import static com.example.resilient_api.infrastructure.entrypoints.RouterRest.BOOTCAMPS;
import static com.example.resilient_api.infrastructure.entrypoints.RouterRest.ENROLLMENTS;
import static com.example.resilient_api.infrastructure.entrypoints.RouterRest.MOST_ENROLLMENTS;
import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.ADMIN_ROLE;
import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.ROLE_HEADER;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Configuration
public class BootcampReportOpenApiConfig {
    @Bean
    public OpenApiCustomizer bootcampReportOpenApi() {
        return api -> {
            if (api.getComponents() == null) {
                api.setComponents(new Components());
            }
            List.of(BootcampReportRequest.class, EnrollmentRequest.class, ReportErrorResponse.class,
                            BootcampReportResponse.class)
                    .forEach(type -> ModelConverters.getInstance().readAll(type)
                            .forEach(api.getComponents()::addSchemas));
            api.path(BOOTCAMPS, new PathItem().post(registerBootcamp()));
            api.path(ENROLLMENTS, new PathItem().post(registerEnrollment()));
            api.path(BOOTCAMP, new PathItem().delete(deleteBootcamp()));
            api.path(MOST_ENROLLMENTS, new PathItem().get(findWithMostEnrollments()));
        };
    }

    private static Operation registerBootcamp() {
        return operation("registerBootcampReport", "Registrar el reporte inicial de un bootcamp",
                "Cuenta las capacidades y tecnologías únicas por ID. Un reintento conserva el primer documento.")
                .requestBody(body(BootcampReportRequest.class))
                .responses(postResponses("201", "Reporte registrado o ya existente."));
    }

    private static Operation registerEnrollment() {
        return operation("registerBootcampEnrollmentReport", "Registrar una inscripción",
                "Agrega la persona e incrementa el contador una sola vez por personaId.")
                .addParametersItem(bootcampId())
                .requestBody(body(EnrollmentRequest.class))
                .responses(postResponses("200", "Inscripción registrada o ya existente.")
                        .addApiResponse("404", error("No existe el reporte del bootcamp.")));
    }

    private static Operation deleteBootcamp() {
        return operation("deleteBootcampReport", "Eliminar el reporte de un bootcamp",
                "Repetir la eliminación también devuelve éxito.")
                .addParametersItem(bootcampId())
                .responses(result("204", "Reporte eliminado o ya inexistente."));
    }

    private static Operation findWithMostEnrollments() {
        var reports = new ArraySchema().items(reference(BootcampReportResponse.class));
        reports.setMinItems(1);

        return operation("findBootcampReportsWithMostEnrollments", "Consultar los bootcamps con más inscripciones",
                "Retorna todos los bootcamps empatados en el máximo, a partir de sus reportes en MongoDB.")
                .addParametersItem(new Parameter().name(ROLE_HEADER).in("header").required(true)
                        .description("Debe enviarse una vez con el valor exacto ADMIN. No autentica al consumidor.")
                        .schema(new StringSchema()._enum(List.of(ADMIN_ROLE))))
                .responses(new ApiResponses()
                        .addApiResponse("200", new ApiResponse().description("Reportes con mayor inscripción.")
                                .content(json(reports)))
                        .addApiResponse("403", error("Falta la cabecera X-Role: ADMIN o su valor no es válido."))
                        .addApiResponse("404", error("No hay reportes de bootcamps registrados."))
                        .addApiResponse("500", error("Error interno de persistencia.")));
    }

    private static Operation operation(String id, String summary, String description) {
        return new Operation().operationId(id).summary(summary).description(description)
                .tags(List.of("Reportes de bootcamp")).security(List.of());
    }

    private static Parameter bootcampId() {
        return new Parameter().name("bootcampId").in("path").required(true)
                .description("Identificador del bootcamp.").schema(new StringSchema());
    }

    private static RequestBody body(Class<?> type) {
        return new RequestBody().required(true).content(json(type));
    }

    private static ApiResponses postResponses(String status, String description) {
        return result(status, description)
                .addApiResponse("400", error("Solicitud inválida."))
                .addApiResponse("415", error("El contenido debe ser JSON."));
    }

    private static ApiResponses result(String status, String description) {
        return new ApiResponses().addApiResponse(status, new ApiResponse().description(description))
                .addApiResponse("500", error("Error interno de persistencia."));
    }

    private static ApiResponse error(String description) {
        return new ApiResponse().description(description).content(json(ReportErrorResponse.class));
    }

    private static Content json(Class<?> type) {
        return json(reference(type));
    }

    private static Content json(Schema<?> schema) {
        return new Content().addMediaType(APPLICATION_JSON_VALUE, new MediaType().schema(schema));
    }

    private static Schema<?> reference(Class<?> type) {
        return new Schema<>().$ref("#/components/schemas/" + type.getSimpleName());
    }
}
