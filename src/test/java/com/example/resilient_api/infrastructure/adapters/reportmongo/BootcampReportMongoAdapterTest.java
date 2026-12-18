package com.example.resilient_api.infrastructure.adapters.reportmongo;

import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.infrastructure.adapters.reportmongo.entity.BootcampReportDocument;
import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampReportMongoAdapterTest {

    @Mock
    private ReactiveMongoTemplate mongoTemplate;

    private BootcampReportMongoAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new BootcampReportMongoAdapter(mongoTemplate, Mappers.getMapper(BootcampReportMongoMapper.class));
    }

    @Test
    void treatsDuplicateBootcampInsertAsIdempotentWhenDocumentExists() {
        BootcampReport report = BootcampReport.create("bootcamp-1", "Java", "Description",
                "2026-01-01", 30, java.util.List.of());
        when(mongoTemplate.insert(any(BootcampReportDocument.class)))
                .thenReturn(Mono.error(new DuplicateKeyException("duplicate")));
        when(mongoTemplate.exists(any(Query.class), eq(BootcampReportDocument.class))).thenReturn(Mono.just(true));

        StepVerifier.create(adapter.saveIfAbsent(report)).verifyComplete();
    }

    @Test
    void addsEnrollmentAndIncrementsCountAtomically() {
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(BootcampReportDocument.class)
        )).thenReturn(Mono.just(UpdateResult.acknowledged(1, 1L, null)));

        StepVerifier.create(adapter.addEnrollmentIfAbsent(
                        "bootcamp-1",
                        new BootcampReport.EnrolledPerson("person-1", "Ana", "ana@example.com")))
                .verifyComplete();

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(
                any(Query.class),
                updateCaptor.capture(),
                eq(BootcampReportDocument.class)
        );
        assertEquals(1, updateCaptor.getValue().getUpdateObject()
                .get("$inc", org.bson.Document.class).getInteger("cantidadInscritos"));
        verify(mongoTemplate, never()).exists(any(Query.class), eq(BootcampReportDocument.class));
    }

    @Test
    void treatsRepeatedEnrollmentAsIdempotentWhenBootcampExists() {
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(BootcampReportDocument.class)
        )).thenReturn(Mono.just(UpdateResult.acknowledged(0, 0L, null)));
        when(mongoTemplate.exists(any(Query.class), eq(BootcampReportDocument.class))).thenReturn(Mono.just(true));

        StepVerifier.create(adapter.addEnrollmentIfAbsent(
                        "bootcamp-1",
                        new BootcampReport.EnrolledPerson("person-1", "Ana", "ana@example.com")))
                .verifyComplete();
    }

    @Test
    void reportsMissingBootcampWhenEnrollmentCannotFindDocument() {
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(BootcampReportDocument.class)
        )).thenReturn(Mono.just(UpdateResult.acknowledged(0, 0L, null)));
        when(mongoTemplate.exists(any(Query.class), eq(BootcampReportDocument.class))).thenReturn(Mono.just(false));

        StepVerifier.create(adapter.addEnrollmentIfAbsent(
                        "missing",
                        new BootcampReport.EnrolledPerson("person-1", "Ana", "ana@example.com")))
                .expectError(BusinessException.class)
                .verify();
    }

}
