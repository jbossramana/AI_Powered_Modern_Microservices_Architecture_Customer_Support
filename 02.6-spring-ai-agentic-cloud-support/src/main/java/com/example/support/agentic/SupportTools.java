package com.example.support.agentic;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Pretend cloud-support systems (monitoring, logs, billing, ticketing, IAM ...).
 * All data is hard-coded so students can run everything without real cloud accounts.
 * The agentic orchestrator chooses which of these tools to call, and in what order.
 */
@Component
public class SupportTools {

    public record Tool(String name, String args, String description,
                       Function<Map<String, String>, String> fn) {}

    private final Map<String, Tool> tools = new LinkedHashMap<>();

    public SupportTools() {
        // ---- Outage scenario ----
        reg("check_service_status", "region", "Check health of the service in a region",
                a -> "Region " + get(a, "region", "us-east-1")
                        + ": load balancer DEGRADED, 2 of 4 instances failing health checks (503 errors).");
        reg("find_affected_customers", "region", "Count other customers affected in a region",
                a -> "37 other customers in " + get(a, "region", "us-east-1") + " report the same 503 errors.");
        reg("get_recent_logs", "region", "Fetch recent deployments and error logs",
                a -> "Deployment v2.14 rolled out 20 minutes ago. Logs: 'upstream connection pool exhausted' on instances i-0a1b and i-0c3d.");
        reg("restart_instance", "instance", "Restart a failing instance (approved remediation)",
                a -> "FAILED: " + get(a, "instance", "i-0a1b")
                        + " restarted but health check is still failing. Manual engineering fix needed.");
        reg("escalate_to_engineering", "summary", "Escalate the problem to the on-call engineering team",
                a -> "Escalated to on-call engineering (P1). Summary sent: " + get(a, "summary", "n/a"));

        // ---- Billing scenario ----
        reg("get_invoice", "customer_id", "Get the customer's current-month invoice and usage",
                a -> "Customer " + get(a, "customer_id", "48213")
                        + ": billed $740.00 for 1,200 compute hours this month.");
        reg("get_contract_pricing", "customer_id", "Get contracted price and included hours",
                a -> "Contract for " + get(a, "customer_id", "48213")
                        + ": 900 compute hours included, expected charge $540.00. Refund policy: credits allowed for billing errors.");
        reg("issue_credit", "customer_id, amount", "Issue a billing credit. Agent approval limit is $500",
                a -> {
                    double amount = parseAmount(get(a, "amount", "0"));
                    return amount > 500
                            ? "DENIED: $" + amount + " exceeds the $500 approval limit. Routed to a manager for approval."
                            : "Credit of $" + amount + " issued to customer " + get(a, "customer_id", "48213") + ".";
                });

        // ---- Proactive rate-limit scenario ----
        reg("list_rate_limited_customers", "", "List customers hitting repeated API rate-limit (429) errors",
                a -> "Customers with repeated 429 errors: 51007 (Globex Ltd, 4,200 errors), 48213 (Acme Corp, 310 errors).");
        reg("analyze_api_usage", "customer_id", "Analyze API usage to find the root cause",
                a -> "Customer " + get(a, "customer_id", "51007")
                        + ": " + ("51007".equals(get(a, "customer_id", "")) 
                        ? "traffic is 6x the Starter plan limit (legitimate growth). Recommend plan upgrade to Business."
                        : "a retry loop in the client code is sending bursts. Recommend adding exponential backoff."));

        // ---- Onboarding scenario ----
        reg("create_accounts", "company", "Create cloud accounts for a new customer",
                a -> "Accounts created for " + get(a, "company", "Acme Corp") + " (admin + billing).");
        reg("assign_support_tier", "company, tier", "Assign a support tier",
                a -> get(a, "company", "Acme Corp") + " assigned to support tier " + get(a, "tier", "Gold") + ".");
        reg("grant_access", "company", "Grant console and API access",
                a -> "BLOCKED: access for " + get(a, "company", "Acme Corp") + " is waiting for security approval.");
        reg("schedule_kickoff_call", "company", "Schedule the kickoff call",
                a -> "Kickoff call with " + get(a, "company", "Acme Corp") + " scheduled for next Tuesday 10:00.");
        reg("send_welcome_pack", "company", "Send the welcome pack email",
                a -> "Welcome pack sent to " + get(a, "company", "Acme Corp") + ".");

        // ---- Security scenario ----
        reg("get_login_activity", "customer_id", "Get recent login activity for an account",
                a -> "Customer " + get(a, "customer_id", "48213")
                        + ": 14 logins in 10 minutes from 3 countries (US, RU, BR), new device, no MFA prompt passed. SUSPICIOUS.");
        reg("lock_account", "customer_id", "Lock an account",
                a -> "Account " + get(a, "customer_id", "48213") + " locked.");
        reg("open_security_case", "summary, evidence", "Open a security case with evidence",
                a -> "Security case SEC-1042 opened. Evidence attached: " + get(a, "evidence", "n/a"));

        // ---- Shared ----
        reg("notify_customer", "message", "Send a message to the customer",
                a -> "Customer notified: \"" + get(a, "message", "") + "\"");
        reg("update_ticket", "note", "Add a note to the support ticket",
                a -> "Ticket updated: " + get(a, "note", ""));
        reg("open_ticket", "summary", "Open a ticket for a human agent",
                a -> "Ticket TKT-7781 opened for a human agent: " + get(a, "summary", ""));
    }

    private void reg(String name, String args, String description, Function<Map<String, String>, String> fn) {
        tools.put(name, new Tool(name, args, description, fn));
    }

    public boolean has(String name) {
        return tools.containsKey(name);
    }

    public String run(String name, Map<String, String> args) {
        return tools.get(name).fn().apply(args);
    }

    /** Text list of tools shown to the LLM planner. */
    public String describe() {
        return tools.values().stream()
                .map(t -> "- " + t.name() + "(" + t.args() + "): " + t.description())
                .collect(Collectors.joining("\n"));
    }

    private static String get(Map<String, String> a, String key, String def) {
        String v = a.get(key);
        return v == null || v.isBlank() ? def : v;
    }

    private static double parseAmount(String s) {
        try {
            return Double.parseDouble(s.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
