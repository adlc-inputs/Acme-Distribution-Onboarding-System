package com.rcpl.platform.support;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/** Request/response payloads for the login-page support chatbot's ticket-creation endpoint. */
public final class SupportDtos {

    private SupportDtos() {}

    public record TranscriptMessageDto(@NotBlank String role, @NotBlank String text) {
    }

    // Only email is ever collected in chat now (name/phone aren't asked at all) — none of the
    // three are @NotBlank, so a blank value never turns a ticket into a 400.
    public record SupportTicketRequest(
            String name, String email, String phone,
            @NotBlank String issueSummary, @NotBlank String scenario,
            @NotEmpty List<@Valid TranscriptMessageDto> transcript) {
    }

    public record SupportTicketResponse(String ticketNumber, String priority, String targetResponse, String assignedTeam) {
    }
}
