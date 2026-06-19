package org.stockmarket.stockapi.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standardized API error envelope returned by GlobalExceptionHandler.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    private int status;
    private String error;
    private String message;
    private String path;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    /** Populated when multiple validation errors exist (field → message). */
    private Map<String, String> validationErrors;
}

