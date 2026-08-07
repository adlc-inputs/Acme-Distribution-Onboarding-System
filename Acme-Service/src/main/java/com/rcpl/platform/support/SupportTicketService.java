package com.rcpl.platform.support;

import java.util.List;
import java.util.Set;

import com.rcpl.platform.common.Ids;
import com.rcpl.platform.support.SupportDtos.SupportTicketRequest;
import com.rcpl.platform.support.SupportDtos.SupportTicketResponse;
import com.rcpl.platform.support.SupportDtos.TranscriptMessageDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Turns a login-page support-chat conversation into a ServiceNow Incident (or, if ServiceNow
 * is disabled/unreachable, a locally-generated fallback ticket number so the chat still
 * completes gracefully). No local persistence — every ticket is relayed straight through. */
@Service
public class SupportTicketService {

    private static final Logger log = LoggerFactory.getLogger(SupportTicketService.class);

    // Scenarios that need a human to intervene quickly — mirrors the reference script's
    // "Priority: High" for MFA device replacement.
    private static final Set<String> HIGH_PRIORITY_SCENARIOS = Set.of(
            "MFA device replacement", "Error after signing in", "Account locked — MFA device replacement");

    private final ServiceNowClient serviceNowClient;

    public SupportTicketService(ServiceNowClient serviceNowClient) {
        this.serviceNowClient = serviceNowClient;
    }

    public SupportTicketResponse createTicket(SupportTicketRequest req) {
        boolean highPriority = HIGH_PRIORITY_SCENARIOS.contains(req.scenario());
        String priority = highPriority ? "High" : "Moderate";
        String targetResponse = highPriority ? "Within 2 business hours" : "Within 1 business day";
        String assignedTeam = req.scenario().contains("MFA") ? "Identity and Access Support" : "Partner Support";

        if (!serviceNowClient.isEnabled()) {
            log.info("ServiceNow disabled; returning local fallback ticket for scenario '{}'", req.scenario());
            return new SupportTicketResponse(Ids.newId("LOCAL"), priority, targetResponse, assignedTeam);
        }

        try {
            ServiceNowIncidentRequest incidentReq = new ServiceNowIncidentRequest(
                    "Login support: " + req.scenario(),
                    buildDescription(req),
                    highPriority ? "1" : "2",
                    highPriority ? "1" : "2",
                    "inquiry");
            ServiceNowIncidentResult result = serviceNowClient.createIncident(incidentReq);
            return new SupportTicketResponse(result.number(), priority, targetResponse, assignedTeam);
        } catch (Exception ex) {
            log.error("ServiceNow ticket creation failed for scenario '{}': {}", req.scenario(), ex.getMessage(), ex);
            return new SupportTicketResponse(Ids.newId("LOCAL"), priority, targetResponse, assignedTeam);
        }
    }

    private String buildDescription(SupportTicketRequest req) {
        StringBuilder sb = new StringBuilder();
        if (req.name() != null && !req.name().isBlank()) sb.append("Reported by: ").append(req.name()).append('\n');
        if (req.email() != null && !req.email().isBlank()) sb.append("Email: ").append(req.email()).append('\n');
        if (req.phone() != null && !req.phone().isBlank()) sb.append("Phone: ").append(req.phone()).append('\n');
        sb.append("Issue: ").append(req.issueSummary()).append("\n\n");
        sb.append("--- Chat transcript ---\n");
        List<TranscriptMessageDto> transcript = req.transcript();
        for (TranscriptMessageDto m : transcript) {
            sb.append("bot".equals(m.role()) ? "Bot: " : "User: ").append(m.text()).append('\n');
        }
        return sb.toString();
    }
}
