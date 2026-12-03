package com.example.support.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class SupportTools {

    @Tool(description = "Look up the demonstration support ticket status using its ticket ID. Use only IDs such as T1001 or T1002.")
    public String getTicketStatus(String ticketId) {
        return switch (ticketId == null ? "" : ticketId.toUpperCase()) {
            case "T1001" -> "Ticket T1001: OPEN. Category: login issue. Last updated: today. This is sample data.";
            case "T1002" -> "Ticket T1002: RESOLVED. Category: duplicate payment query. This is sample data.";
            default -> "No demonstration ticket was found for ID " + ticketId + ".";
        };
    }
}
