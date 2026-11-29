package com.carbonx.trading.api.error;

import com.carbonx.trading.api.dto.ApiError;
import feign.FeignException;
import feign.Request;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerFeignTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void insufficientFundsFromLedgerIs422Not500() {
        FeignException ex = new FeignException.UnprocessableEntity("hold failed", request(),
                "{\"code\":\"INSUFFICIENT_FUNDS\"}".getBytes(), Map.of());

        ResponseEntity<ApiError> response = handler.handleFeign(ex, mock(HttpServletRequest.class));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().code()).isEqualTo("INSUFFICIENT_FUNDS");
    }

    @Test
    void downstreamUnavailableIs503() {
        FeignException ex = new FeignException.ServiceUnavailable("down", request(), null, Map.of());

        ResponseEntity<ApiError> response = handler.handleFeign(ex, mock(HttpServletRequest.class));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void missingIdempotencyHeaderIs400() throws Exception {
        var parameter = new org.springframework.core.MethodParameter(
                getClass().getDeclaredMethod("withHeader", String.class), 0);
        var ex = new org.springframework.web.bind.MissingRequestHeaderException("Idempotency-Key", parameter);
        ResponseEntity<ApiError> response = handler.handleUnreadable(ex, mock(HttpServletRequest.class));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private void withHeader(@org.springframework.web.bind.annotation.RequestHeader("Idempotency-Key") String key) {
    }

    private static Request request() {
        return Request.create(Request.HttpMethod.POST, "http://ledger-service/api/v1/internal/wallets/hold",
                Map.of(), (byte[]) null, java.nio.charset.StandardCharsets.UTF_8);
    }
}
