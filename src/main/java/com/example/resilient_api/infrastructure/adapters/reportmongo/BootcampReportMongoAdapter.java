package com.example.resilient_api.infrastructure.adapters.reportmongo;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import com.example.resilient_api.infrastructure.adapters.reportmongo.entity.BootcampReportDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class BootcampReportMongoAdapter implements BootcampReportRepositoryPort {

    private static final Aggregation MOST_ENROLLMENTS = Aggregation.newAggregation(
            Aggregation.stage("""
                    { "$setWindowFields": {
                        "sortBy": { "cantidadInscritos": -1 },
                        "output": { "posicion": { "$denseRank": {} } }
                    } }
                    """),
            Aggregation.match(Criteria.where("posicion").is(1))
    );

    private final ReactiveMongoTemplate mongoTemplate;
    private final BootcampReportMongoMapper mapper;

    @Override
    public Mono<Void> saveIfAbsent(BootcampReport report) {
        BootcampReportDocument document = mapper.toDocument(report);
        return mongoTemplate.insert(document)
                .then()
                .onErrorResume(DuplicateKeyException.class, error ->
                        mongoTemplate.exists(bootcampQuery(report.bootcampId()), BootcampReportDocument.class)
                                .flatMap(exists -> exists ? Mono.empty() : Mono.error(error))
                );
    }

    @Override
    public Mono<Void> addEnrollmentIfAbsent(String bootcampId, BootcampReport.EnrolledPerson person) {
        Query enrollmentQuery = Query.query(
                Criteria.where("bootcampId").is(bootcampId)
                        .and("personasInscritas.personaId").ne(person.personaId())
        );
        Update update = new Update()
                .push("personasInscritas", mapper.toPerson(person))
                .inc("cantidadInscritos", 1);

        return mongoTemplate.updateFirst(enrollmentQuery, update, BootcampReportDocument.class)
                .flatMap(result -> result.getMatchedCount() > 0
                        ? Mono.empty()
                        : mongoTemplate.exists(bootcampQuery(bootcampId), BootcampReportDocument.class)
                                .flatMap(exists -> exists
                                        ? Mono.empty()
                                        : Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_REPORT_NOT_FOUND))));
    }

    @Override
    public Mono<Void> deleteByBootcampId(String bootcampId) {
        return mongoTemplate.remove(bootcampQuery(bootcampId), BootcampReportDocument.class).then();
    }

    @Override
    public Flux<BootcampReport> findWithMostEnrollments() {
        return mongoTemplate.aggregate(MOST_ENROLLMENTS, BootcampReportDocument.class, BootcampReportDocument.class)
                .map(mapper::toDomain);
    }

    private static Query bootcampQuery(String bootcampId) {
        return Query.query(Criteria.where("bootcampId").is(bootcampId));
    }
}
