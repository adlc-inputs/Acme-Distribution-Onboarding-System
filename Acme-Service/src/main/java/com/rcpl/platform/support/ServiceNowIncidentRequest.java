package com.rcpl.platform.support;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Fields sent to ServiceNow's Table API on {@code POST /api/now/table/incident}. */
public record ServiceNowIncidentRequest(
        @JsonProperty("short_description") String shortDescription,
        String description,
        String urgency,
        String impact,
        String category) {
}
