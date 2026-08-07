package com.rcpl.platform.support;

import com.rcpl.platform.support.SupportDtos.SupportTicketRequest;
import com.rcpl.platform.support.SupportDtos.SupportTicketResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public (unauthenticated) endpoint the login-page support chatbot calls to raise a ticket —
 * mirrors {@code /auth/login}'s public-route treatment in {@link com.rcpl.platform.config.SecurityConfig}. */
@RestController
@RequestMapping("/support")
public class SupportTicketController {

    private final SupportTicketService supportTicketService;

    public SupportTicketController(SupportTicketService supportTicketService) {
        this.supportTicketService = supportTicketService;
    }

    @PostMapping("/tickets")
    public SupportTicketResponse createTicket(@Valid @RequestBody SupportTicketRequest req) {
        return supportTicketService.createTicket(req);
    }
}
