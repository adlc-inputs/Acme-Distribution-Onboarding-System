package com.rcpl.platform.support;

/** The only field of the created Incident we read back — its human-readable ticket number
 * (e.g. "INC0010234"). Everything else this feature needs (priority label, assigned team,
 * target response time) is computed locally in {@link SupportTicketService}, not read from
 * ServiceNow, since a demo instance's assignment rules aren't guaranteed deterministic. */
public record ServiceNowIncidentResult(String number) {
}
