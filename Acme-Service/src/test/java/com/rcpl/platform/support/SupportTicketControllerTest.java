package com.rcpl.platform.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rcpl.platform.auth.JwtService;
import com.rcpl.platform.auth.repository.UserRepository;
import com.rcpl.platform.config.SecurityConfig;
import com.rcpl.platform.support.SupportDtos.SupportTicketResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Verifies the public route accepts a request shape with only email/scenario/transcript filled in
 * (name and phone are no longer collected in chat at all) and still rejects a genuinely missing
 * required field (scenario), without requiring authentication either way. */
@WebMvcTest(SupportTicketController.class)
@Import(SecurityConfig.class)
class SupportTicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SupportTicketService supportTicketService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @Test
    void createTicket_isPubliclyAccessibleAndAcceptsBlankEmail() throws Exception {
        when(supportTicketService.createTicket(any())).thenReturn(
                new SupportTicketResponse("LOCAL-abc123def456", "High", "Within 2 business hours", "Identity and Access Support"));

        mockMvc.perform(post("/support/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sarah Collins","email":"","phone":"555-0100","issueSummary":"MFA device replaced",
                                 "scenario":"MFA device replacement","transcript":[{"role":"user","text":"I changed my mobile."}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"ticketNumber":"LOCAL-abc123def456","priority":"High","targetResponse":"Within 2 business hours","assignedTeam":"Identity and Access Support"}
                        """));
    }

    @Test
    void createTicket_withOnlyEmailScenarioAndTranscript_succeeds() throws Exception {
        when(supportTicketService.createTicket(any())).thenReturn(
                new SupportTicketResponse("LOCAL-abc123def456", "Moderate", "Within 1 business day", "Partner Support"));

        mockMvc.perform(post("/support/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"vinothj@aidenai.com","phone":"","issueSummary":"Forgot password",
                                 "scenario":"Forgot password","transcript":[{"role":"user","text":"hi"}]}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void createTicket_missingRequiredScenarioField_returns400() throws Exception {
        mockMvc.perform(post("/support/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"a@b.com","phone":"","issueSummary":"x",
                                 "scenario":"","transcript":[{"role":"user","text":"hi"}]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicket_emptyTranscript_returns400() throws Exception {
        mockMvc.perform(post("/support/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sarah Collins","email":"","phone":"555-0100","issueSummary":"x",
                                 "scenario":"Forgot password","transcript":[]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
