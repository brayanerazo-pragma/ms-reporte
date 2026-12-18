package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.api.BootcampReportServicePort;
import com.example.resilient_api.domain.spi.BootcampReportRepositoryPort;
import com.example.resilient_api.domain.usecase.BootcampReportUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BootcampReportConfig {

    @Bean
    public BootcampReportServicePort bootcampReportServicePort(BootcampReportRepositoryPort repository) {
        return new BootcampReportUseCase(repository);
    }
}
