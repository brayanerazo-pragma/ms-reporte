package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampReportUseCaseTest {
    @Mock
    private BootcampReportRepositoryPort repository;

    @Test
    void returnsEveryWinnerProvidedByTheRepository() {
        var first = BootcampReport.create("b1", "Java", "Formación", "2027-01-15", 30, List.of());
        var second = BootcampReport.create("b2", "Web", "Formación", "2027-02-15", 20, List.of());
        when(repository.findWithMostEnrollments()).thenReturn(Flux.just(first, second));

        StepVerifier.create(new BootcampReportUseCase(repository).findWithMostEnrollments())
                .expectNext(List.of(first, second))
                .verifyComplete();
    }

    @Test
    void reportsAnEmptyCollectionAsABusinessError() {
        when(repository.findWithMostEnrollments()).thenReturn(Flux.empty());

        StepVerifier.create(new BootcampReportUseCase(repository).findWithMostEnrollments())
                .expectErrorSatisfies(error -> assertThat(error).isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getTechnicalMessage()).isEqualTo(TechnicalMessage.NO_BOOTCAMP_REPORTS)))
                .verify();
    }
}
