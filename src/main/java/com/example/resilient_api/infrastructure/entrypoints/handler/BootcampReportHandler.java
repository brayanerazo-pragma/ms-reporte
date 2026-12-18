package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.BootcampReportServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.report.BootcampReportRequestMapper;
import com.example.resilient_api.infrastructure.entrypoints.report.BootcampReportResponseMapper;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportRequest;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.EnrollmentRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.ADMIN_ROLE;
import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.ROLE_HEADER;

@Component
@RequiredArgsConstructor
public class BootcampReportHandler {

    private final BootcampReportServicePort service;
    private final BootcampReportRequestMapper requestMapper;
    private final BootcampReportResponseMapper responseMapper;
    private final Validator validator;

    public Mono<ServerResponse> registerBootcamp(ServerRequest request) {
        return validatedBody(request, BootcampReportRequest.class)
                .map(requestMapper::toDomain)
                .flatMap(service::registerBootcamp)
                .then(ServerResponse.status(HttpStatus.CREATED).build());
    }

    public Mono<ServerResponse> registerEnrollment(ServerRequest request) {
        String bootcampId = request.pathVariable("bootcampId");
        return validatedBody(request, EnrollmentRequest.class)
                .map(requestMapper::toDomain)
                .flatMap(person -> service.registerEnrollment(bootcampId, person))
                .then(ServerResponse.ok().build());
    }

    public Mono<ServerResponse> deleteBootcamp(ServerRequest request) {
        return service.deleteBootcamp(request.pathVariable("bootcampId"))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> findWithMostEnrollments(ServerRequest request) {
        if (!List.of(ADMIN_ROLE).equals(request.headers().header(ROLE_HEADER))) {
            return Mono.error(() -> new BusinessException(TechnicalMessage.REPORT_ACCESS_FORBIDDEN));
        }

        return service.findWithMostEnrollments()
                .map(responseMapper::toResponse)
                .flatMap(reports -> ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(reports));
    }

    private <T> Mono<T> validatedBody(ServerRequest request, Class<T> type) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("Request body is required")))
                .map(this::validate);
    }

    private <T> T validate(T body) {
        Set<ConstraintViolation<T>> violations = validator.validate(body);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return body;
    }
}
