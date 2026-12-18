package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;

@Component
class ErrorResponseTranslator {

    ErrorResponse translate(Throwable exception) {
        if (exception instanceof BusinessException businessException) {
            TechnicalMessage message = businessException.getTechnicalMessage();
            HttpStatus status = switch (message) {
                case BOOTCAMP_REPORT_NOT_FOUND, NO_BOOTCAMP_REPORTS, RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
                case REPORT_ACCESS_FORBIDDEN -> HttpStatus.FORBIDDEN;
                default -> HttpStatus.BAD_REQUEST;
            };
            return new ErrorResponse(status, message);
        }
        if (exception instanceof UnsupportedMediaTypeStatusException) {
            return new ErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, TechnicalMessage.UNSUPPORTED_MEDIA_TYPE);
        }
        if (exception instanceof ConstraintViolationException || exception instanceof ServerWebInputException) {
            return new ErrorResponse(HttpStatus.BAD_REQUEST, TechnicalMessage.INVALID_PARAMETERS);
        }
        if (exception instanceof ResponseStatusException responseException) {
            HttpStatus status = HttpStatus.resolve(responseException.getStatusCode().value());
            if (status != null && status.is4xxClientError()) {
                TechnicalMessage message = status == HttpStatus.NOT_FOUND
                        ? TechnicalMessage.RESOURCE_NOT_FOUND
                        : TechnicalMessage.INVALID_REQUEST;
                return new ErrorResponse(status, message);
            }
        }
        return new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, TechnicalMessage.INTERNAL_ERROR);
    }

    record ErrorResponse(HttpStatus status, TechnicalMessage message) {
    }
}
