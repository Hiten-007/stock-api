package org.stockmarket.stockapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Configures a RestClient bean pre-wired to the Gemini API base URL.
 * The API key is injected per-request as a query parameter.
 */
@Configuration
public class GeminiConfig {

    @Value("${gemini.base-url}")
    private String geminiBaseUrl;

    @Bean(name = "geminiRestClient")
    public RestClient geminiRestClient() {
        return RestClient.builder()
                .baseUrl(geminiBaseUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
