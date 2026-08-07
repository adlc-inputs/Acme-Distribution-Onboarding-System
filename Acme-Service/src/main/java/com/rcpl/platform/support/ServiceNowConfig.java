package com.rcpl.platform.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Builds the one {@link RestClient} {@link ServiceNowClient} talks to, with explicit
 * connect/read timeouts so a hung ServiceNow instance fails fast (and falls back to a local
 * ticket) instead of leaving the chat request hanging indefinitely. Kept as its own bean —
 * rather than built inline in {@link ServiceNowClient}'s constructor — so tests can hand
 * {@link ServiceNowClient} a {@code RestClient} wired to a mock server directly, without this
 * timeout-setting requestFactory call overwriting the mock's. */
@Configuration
public class ServiceNowConfig {

    @Bean
    public RestClient serviceNowRestClient(
            RestClient.Builder builder,
            @Value("${app.servicenow.instance-url}") String instanceUrl,
            @Value("${app.servicenow.username}") String username,
            @Value("${app.servicenow.password}") String password) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(12_000);
        return builder
                .baseUrl(instanceUrl)
                .requestFactory(requestFactory)
                .defaultHeaders(h -> {
                    h.setBasicAuth(username, password);
                    h.setContentType(MediaType.APPLICATION_JSON);
                })
                .build();
    }
}
