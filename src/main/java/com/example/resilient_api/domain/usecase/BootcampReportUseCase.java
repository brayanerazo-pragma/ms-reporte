package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.BootcampReportServicePort;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class BootcampReportUseCase implements BootcampReportServicePort {

    private final BootcampReportRepositoryPort repository;

    @Override
    public Mono<Void> registerBootcamp(BootcampReport report) {
        return repository.saveIfAbsent(report);
    }

    @Override
    public Mono<Void> registerEnrollment(String bootcampId, BootcampReport.EnrolledPerson person) {
        return repository.addEnrollmentIfAbsent(bootcampId, person);
    }

    @Override
    public Mono<Void> deleteBootcamp(String bootcampId) {
        return repository.deleteByBootcampId(bootcampId);
    }
}
