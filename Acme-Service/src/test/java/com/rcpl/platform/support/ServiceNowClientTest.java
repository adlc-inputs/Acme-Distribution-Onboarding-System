package com.rcpl.platform.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ServiceNowClientTest {

    private static RestClient.Builder newBuilder() {
        return RestClient.builder().baseUrl("https://dev.example.service-now.com");
    }

    @Test
    void createIncident_postsToTableApiAndParsesTicketNumber() {
        RestClient.Builder builder = newBuilder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.short_description").value("Login support: Account locked"))
                .andExpect(jsonPath("$.urgency").value("1"))
                .andRespond(withSuccess(
                        "{\"result\":{\"number\":\"INC0010234\"}}", MediaType.APPLICATION_JSON));

        ServiceNowClient client = new ServiceNowClient(builder.build(), true);

        ServiceNowIncidentResult result = client.createIncident(new ServiceNowIncidentRequest(
                "Login support: Account locked", "details here", "1", "1", "inquiry"));

        assertThat(result.number()).isEqualTo("INC0010234");
        server.verify();
    }

    @Test
    void createIncident_whenServiceNowReturnsEmptyResult_throws() {
        RestClient.Builder builder = newBuilder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andRespond(withSuccess("{\"result\":null}", MediaType.APPLICATION_JSON));

        ServiceNowClient client = new ServiceNowClient(builder.build(), true);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                client.createIncident(new ServiceNowIncidentRequest("x", "y", "1", "1", "inquiry")));

        // A single call, not retried — an empty result is a deterministic application-level
        // problem, not a transient network failure, so a second attempt would never help.
        server.verify();
    }

    @Test
    void createIncident_retriesOnceOnTransientNetworkFailureThenSucceeds() {
        RestClient.Builder builder = newBuilder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andRespond(request -> { throw new java.io.IOException("simulated transient network failure"); });
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andRespond(withSuccess("{\"result\":{\"number\":\"INC0099999\"}}", MediaType.APPLICATION_JSON));

        ServiceNowClient client = new ServiceNowClient(builder.build(), true);

        ServiceNowIncidentResult result = client.createIncident(
                new ServiceNowIncidentRequest("x", "y", "1", "1", "inquiry"));

        assertThat(result.number()).isEqualTo("INC0099999");
        server.verify();
    }

    @Test
    void createIncident_throwsAfterExhaustingRetries() {
        RestClient.Builder builder = newBuilder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andRespond(request -> { throw new java.io.IOException("fail 1"); });
        server.expect(requestTo("https://dev.example.service-now.com/api/now/table/incident"))
                .andRespond(request -> { throw new java.io.IOException("fail 2"); });

        ServiceNowClient client = new ServiceNowClient(builder.build(), true);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.web.client.RestClientException.class, () ->
                        client.createIncident(new ServiceNowIncidentRequest("x", "y", "1", "1", "inquiry")));

        server.verify();
    }
}
