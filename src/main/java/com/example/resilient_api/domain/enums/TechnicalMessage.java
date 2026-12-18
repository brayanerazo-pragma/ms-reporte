package com.example.resilient_api.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500","Something went wrong, please try again", ""),
    INVALID_REQUEST("400", "Bad Request, please verify data", ""),
    INVALID_PARAMETERS(INVALID_REQUEST.getCode(), "Bad Parameters, please verify data", ""),
    UNSUPPORTED_OPERATION("501", "Method not supported, please try again", ""),
    BOOTCAMP_REPORT_NOT_FOUND("404", "No se encontró el reporte del bootcamp.", "bootcampId"),
    NO_BOOTCAMP_REPORTS("404", "No hay reportes de bootcamps registrados.", ""),
    REPORT_ACCESS_FORBIDDEN("403", "Se requiere la cabecera X-Role: ADMIN.", "X-Role"),
    RESOURCE_NOT_FOUND("404", "The requested resource was not found", ""),
    UNSUPPORTED_MEDIA_TYPE("415", "Content type is not supported", "");

    private final String code;
    private final String message;
    private final String param;
}