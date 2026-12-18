package com.example.resilient_api.infrastructure.entrypoints.report;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.BootcampReport;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.BootcampReportRequest;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.EnrollmentRequest;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = MapStructConfig.class)
public interface BootcampReportRequestMapper {
    default BootcampReport toDomain(BootcampReportRequest request) {
        return BootcampReport.create(request.bootcampId(), request.nombre(), request.descripcion(),
                request.fechaLanzamiento(), request.duracion(), toCapacities(request.capacidades()));
    }

    List<BootcampReport.Capacity> toCapacities(List<BootcampReportRequest.CapacityRequest> capacities);

    BootcampReport.Capacity toCapacity(BootcampReportRequest.CapacityRequest capacity);

    BootcampReport.Technology toTechnology(BootcampReportRequest.TechnologyRequest technology);

    BootcampReport.EnrolledPerson toDomain(EnrollmentRequest request);
}
