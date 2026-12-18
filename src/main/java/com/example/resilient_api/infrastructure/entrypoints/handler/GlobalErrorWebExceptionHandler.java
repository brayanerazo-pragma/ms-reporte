package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.infrastructure.entrypoints.handler.ErrorResponseTranslator.ErrorResponse;
import com.example.resilient_api.infrastructure.entrypoints.report.dto.ReportErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;

@Component
@Order(-1) // Before WebFlux's status handler so client errors keep the JSON body.
@RequiredArgsConstructor
@Slf4j
public class GlobalErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;
    private final ErrorResponseTranslator translator;

    @Override
    @NonNull
    public Mono<Void> handle(@NonNull ServerWebExchange exchange, @NonNull Throwable exception) {
        var response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(exception);
        }

        ErrorResponse error = translator.translate(exception);
        if (error.status().is5xxServerError()) {
            log.error("Unhandled request error", exception);
        }
        response.setStatusCode(error.status());
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String messageId = exchange.getRequest().getHeaders().getFirst(X_MESSAGE_ID);
        var body = ReportErrorResponse.from(error.message(), messageId);
        return response.writeWith(Mono.fromCallable(() -> objectMapper.writeValueAsBytes(body))
                .map(response.bufferFactory()::wrap));
    }
}
