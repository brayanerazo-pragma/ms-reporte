package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.handler.BootcampReportHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RouterRest {
    public static final String BOOTCAMPS = "/reportes/bootcamps";
    public static final String BOOTCAMP = BOOTCAMPS + "/{bootcampId}";
    public static final String ENROLLMENTS = BOOTCAMP + "/inscripciones";
    public static final String MOST_ENROLLMENTS = BOOTCAMPS + "/mayor-inscripcion";

    @Bean
    public RouterFunction<ServerResponse> routerFunction(BootcampReportHandler handler) {
        return route()
                .POST(BOOTCAMPS, handler::registerBootcamp)
                .POST(ENROLLMENTS, handler::registerEnrollment)
                .DELETE(BOOTCAMP, handler::deleteBootcamp)
                .GET(MOST_ENROLLMENTS, handler::findWithMostEnrollments)
                .build();
    }
}
