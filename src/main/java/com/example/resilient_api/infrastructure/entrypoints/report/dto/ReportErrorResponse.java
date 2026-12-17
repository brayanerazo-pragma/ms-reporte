package com.example.resilient_api.infrastructure.entrypoints.report.dto;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.infrastructure.entrypoints.util.ErrorDTO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Error devuelto por la API.")
public record ReportErrorResponse(
        @Schema(example = "400") String code,
        String message,
        String identifier,
        String date,
        List<ErrorDTO> errors
) {
    public static ReportErrorResponse from(TechnicalMessage message, String identifier) {
        var detail = ErrorDTO.builder()
                .code(message.getCode())
                .message(message.getMessage())
                .param(message.getParam())
                .build();
        return new ReportErrorResponse(detail.getCode(), detail.getMessage(), identifier,
                Instant.now().toString(), List.of(detail));
    }
}
