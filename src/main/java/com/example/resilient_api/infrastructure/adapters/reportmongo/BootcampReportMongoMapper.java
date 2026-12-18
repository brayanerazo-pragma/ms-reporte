package com.example.resilient_api.infrastructure.adapters.reportmongo;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.infrastructure.adapters.reportmongo.entity.BootcampReportDocument;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class)
public interface BootcampReportMongoMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cantidadCapacidades", expression = "java(report.cantidadCapacidades())")
    @Mapping(target = "cantidadTecnologias", expression = "java(report.cantidadTecnologias())")
    @Mapping(target = "cantidadInscritos", expression = "java(report.cantidadInscritos())")
    BootcampReportDocument toDocument(BootcampReport report);

    BootcampReportDocument.Capacity toCapacity(BootcampReport.Capacity capacity);

    BootcampReportDocument.Technology toTechnology(BootcampReport.Technology technology);

    BootcampReportDocument.EnrolledPerson toPerson(BootcampReport.EnrolledPerson person);

    BootcampReport toDomain(BootcampReportDocument document);

    BootcampReport.Capacity toDomain(BootcampReportDocument.Capacity capacity);

    BootcampReport.Technology toDomain(BootcampReportDocument.Technology technology);

    BootcampReport.EnrolledPerson toDomain(BootcampReportDocument.EnrolledPerson person);
}
