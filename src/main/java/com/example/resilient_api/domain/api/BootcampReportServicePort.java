package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.BootcampReport;
import reactor.core.publisher.Mono;

import java.util.List;

public interface BootcampReportServicePort {

    Mono<Void> registerBootcamp(BootcampReport report);

    Mono<Void> registerEnrollment(String bootcampId, BootcampReport.EnrolledPerson person);

    Mono<Void> deleteBootcamp(String bootcampId);

    Mono<List<BootcampReport>> findWithMostEnrollments();
}
