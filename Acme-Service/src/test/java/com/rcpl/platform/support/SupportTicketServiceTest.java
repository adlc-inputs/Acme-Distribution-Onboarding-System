package com.rcpl.platform.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.rcpl.platform.support.SupportDtos.SupportTicketRequest;
import com.rcpl.platform.support.SupportDtos.SupportTicketResponse;
import com.rcpl.platform.support.SupportDtos.TranscriptMessageDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupportTicketServiceTest {

    @Mock
    private ServiceNowClient serviceNowClient;

    @Test
    void createTicket_whenServiceNowEnabled_callsClientAndReturnsItsTicketNumber() {
        when(serviceNowClient.isEnabled()).thenReturn(true);
        when(serviceNowClient.createIncident(any())).thenReturn(new ServiceNowIncidentResult("INC0099887"));
        SupportTicketService service = new SupportTicketService(serviceNowClient);

        SupportTicketResponse resp = service.createTicket(new SupportTicketRequest(
                "Sarah Collins", "sarah@northstarbenefits.com", "555-0100",
                "MFA device replaced", "MFA device replacement",
                List.of(new TranscriptMessageDto("user", "I changed my mobile."))));

        assertThat(resp.ticketNumber()).isEqualTo("INC0099887");
        assertThat(resp.priority()).isEqualTo("High");
        assertThat(resp.targetResponse()).isEqualTo("Within 2 business hours");
        assertThat(resp.assignedTeam()).isEqualTo("Identity and Access Support");
    }

    @Test
    void createTicket_forNonMfaScenario_usesModeratePriorityAndPartnerSupportTeam() {
        when(serviceNowClient.isEnabled()).thenReturn(true);
        when(serviceNowClient.createIncident(any())).thenReturn(new ServiceNowIncidentResult("INC0011111"));
        SupportTicketService service = new SupportTicketService(serviceNowClient);

        SupportTicketResponse resp = service.createTicket(new SupportTicketRequest(
                "Raj Mehta", "raj.mehta@bluecrest.co.in", "555-0101",
                "Forgot password", "Forgot password", List.of()));

        assertThat(resp.priority()).isEqualTo("Moderate");
        assertThat(resp.targetResponse()).isEqualTo("Within 1 business day");
        assertThat(resp.assignedTeam()).isEqualTo("Partner Support");
    }

    @Test
    void createTicket_whenServiceNowDisabled_returnsLocalFallbackWithoutCallingClient() {
        when(serviceNowClient.isEnabled()).thenReturn(false);
        SupportTicketService service = new SupportTicketService(serviceNowClient);

        SupportTicketResponse resp = service.createTicket(new SupportTicketRequest(
                "Raj Mehta", "raj.mehta@bluecrest.co.in", "555-0101",
                "Forgot password", "Forgot password", List.of()));

        assertThat(resp.ticketNumber()).startsWith("LOCAL-");
        verify(serviceNowClient, never()).createIncident(any());
    }

    @Test
    void createTicket_whenServiceNowThrows_returnsLocalFallbackInstead() {
        when(serviceNowClient.isEnabled()).thenReturn(true);
        when(serviceNowClient.createIncident(any())).thenThrow(new RuntimeException("connection refused"));
        SupportTicketService service = new SupportTicketService(serviceNowClient);

        SupportTicketResponse resp = service.createTicket(new SupportTicketRequest(
                "Sarah Collins", "sarah@northstarbenefits.com", "555-0100",
                "Account locked", "Account locked", List.of()));

        assertThat(resp.ticketNumber()).startsWith("LOCAL-");
    }
}
