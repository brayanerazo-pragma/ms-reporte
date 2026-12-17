package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.BootcampReportServicePort;
import com.example.resilient_api.infrastructure.entrypoints.report.BootcampReportRequestMapper;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportRequest;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.EnrollmentRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class BootcampReportHandler {

    private final BootcampReportServicePort service;
    private final BootcampReportRequestMapper mapper;
    private final Validator validator;

    public Mono<ServerResponse> registerBootcamp(ServerRequest request) {
        return validatedBody(request, BootcampReportRequest.class)
                .map(mapper::toDomain)
                .flatMap(service::registerBootcamp)
                .then(ServerResponse.status(HttpStatus.CREATED).build());
    }

    public Mono<ServerResponse> registerEnrollment(ServerRequest request) {
        String bootcampId = request.pathVariable("bootcampId");
        return validatedBody(request, EnrollmentRequest.class)
                .map(mapper::toDomain)
                .flatMap(person -> service.registerEnrollment(bootcampId, person))
                .then(ServerResponse.ok().build());
    }

    public Mono<ServerResponse> deleteBootcamp(ServerRequest request) {
        return service.deleteBootcamp(request.pathVariable("bootcampId"))
                .then(ServerResponse.noContent().build());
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
