package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.BootcampReport;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BootcampReportRepositoryPort {

    Mono<Void> saveIfAbsent(BootcampReport report);

    Mono<Void> addEnrollmentIfAbsent(String bootcampId, BootcampReport.EnrolledPerson person);

    Mono<Void> deleteByBootcampId(String bootcampId);

    Flux<BootcampReport> findWithMostEnrollments();
}
