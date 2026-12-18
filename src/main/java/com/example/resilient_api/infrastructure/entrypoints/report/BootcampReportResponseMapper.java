package com.example.resilient_api.infrastructure.entrypoints.report;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MapStructConfig.class)
public interface BootcampReportResponseMapper {
    List<BootcampReportResponse> toResponse(List<BootcampReport> reports);

    @Mapping(target = "cantidadCapacidades", expression = "java(report.cantidadCapacidades())")
    @Mapping(target = "cantidadTecnologias", expression = "java(report.cantidadTecnologias())")
    @Mapping(target = "cantidadInscritos", expression = "java(report.cantidadInscritos())")
    BootcampReportResponse toResponse(BootcampReport report);

    BootcampReportResponse.CapacityResponse toCapacity(BootcampReport.Capacity capacity);

    BootcampReportResponse.TechnologyResponse toTechnology(BootcampReport.Technology technology);

    BootcampReportResponse.EnrolledPersonResponse toPerson(BootcampReport.EnrolledPerson person);
}
