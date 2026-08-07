package com.rcpl.platform.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Outbound-only client for ServiceNow's Table API. This integration only ever creates an
 * Incident — there is no inbound webhook and no sync/reconciliation (unlike the bidirectional
 * pipeline in the sibling aidenOpsService, which solves a different problem: mirroring ticket
 * state). One call, one purpose: raise a ticket when the login-page support chatbot escalates.
 */
@Component
public class ServiceNowClient {

    private static final Logger log = LoggerFactory.getLogger(ServiceNowClient.class);

    // The target instance is a free ServiceNow Personal Developer Instance — known to be
    // occasionally slow/unresponsive rather than reliably down, so one short retry meaningfully
    // cuts down on unnecessary LOCAL-* fallbacks without materially slowing down the chat.
    private static final int MAX_ATTEMPTS = 2;
    private static final long RETRY_DELAY_MS = 500;

    private final RestClient restClient;
    private final boolean enabled;

    // The RestClient (base URL, auth, timeouts) is built by ServiceNowConfig, not here — see
    // that class for why: building it inline would force this constructor to touch
    // RestClient.Builder.requestFactory(...), which would overwrite whatever request factory a
    // test's MockRestServiceServer.bindTo(builder) already installed.
    public ServiceNowClient(RestClient serviceNowRestClient, @Value("${app.servicenow.enabled}") boolean enabled) {
        this.restClient = serviceNowRestClient;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public ServiceNowIncidentResult createIncident(ServiceNowIncidentRequest request) {
        ServiceNowTableResponse<ServiceNowIncidentResult> response = postWithRetry(request);
        if (response == null || response.result() == null) {
            throw new IllegalStateException("ServiceNow returned an empty response body");
        }
        return response.result();
    }

    // Only network/transport failures (timeouts, connection resets, 5xx) are retried — a
    // successful-but-empty response is a deterministic application-level problem a retry would
    // never fix, so that check stays outside this method (see createIncident above).
    private ServiceNowTableResponse<ServiceNowIncidentResult> postWithRetry(ServiceNowIncidentRequest request) {
        RestClientException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return restClient.post()
                        .uri("/api/now/table/incident")
                        .body(request)
                        .retrieve()
                        .body(new ParameterizedTypeReference<ServiceNowTableResponse<ServiceNowIncidentResult>>() { });
            } catch (RestClientException ex) {
                lastError = ex;
                log.warn("ServiceNow createIncident attempt {}/{} failed: {}", attempt, MAX_ATTEMPTS, ex.getMessage());
                if (attempt < MAX_ATTEMPTS) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        throw lastError;
    }
}
