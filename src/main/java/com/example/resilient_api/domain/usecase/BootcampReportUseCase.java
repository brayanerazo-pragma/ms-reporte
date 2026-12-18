package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.BootcampReportServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;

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

    @Override
    public Mono<List<BootcampReport>> findWithMostEnrollments() {
        return repository.findWithMostEnrollments()
                .collectList()
                .filter(reports -> !reports.isEmpty())
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.NO_BOOTCAMP_REPORTS)));
    }
}
