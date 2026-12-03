package com.example.support.agent;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.example.support.Llm;

/**
 * AI AGENTS: each method does ONE well-defined task and stops.
 * There is no planning and no coordination between them.
 */
@Service
public class SupportAgents {

    private final Llm llm;

    // Pretend help-center
    private static final List<String> KNOWLEDGE_BASE = List.of(
            "Troubleshooting 503 Service Unavailable errors | https://help.example-cloud.com/503-errors",
            "Configuring load balancer health checks | https://help.example-cloud.com/lb-health-checks",
            "Scaling instances behind a load balancer | https://help.example-cloud.com/lb-scaling",
            "Understanding your monthly invoice | https://help.example-cloud.com/billing-invoice",
            "Resetting your console password | https://help.example-cloud.com/reset-password",
            "Managing IAM roles and permissions | https://help.example-cloud.com/iam-roles",
            "Handling API rate limit errors (429) | https://help.example-cloud.com/rate-limits",
            "Choosing the right support plan | https://help.example-cloud.com/support-plans");

    // Pretend customer database
    private static final Map<String, String> CUSTOMERS = Map.of(
            "48213", "customer=Acme Corp; plan=Business; region=us-east-1; supportTier=Gold",
            "51007", "customer=Globex Ltd; plan=Starter; region=eu-west-1; supportTier=Silver");

    public SupportAgents(Llm llm) {
        this.llm = llm;
    }

    /** Agent 1: ticket classification. */
    public String classifyTicket(String ticket) {
        return llm.ask("""
                You are a ticket classification agent for a cloud provider.
                Classify the ticket into exactly one category:
                Billing, Outage, Access/IAM, Performance, How-to.
                Reply in the format: <category> | confidence <0-100>
                Return nothing else.""", ticket);
    }

    /** Agent 2: knowledge retrieval (chooses only from the pretend help-center). */
    public String findArticles(String error) {
        return llm.ask("""
                You are a knowledge-retrieval agent. Choose the 3 most relevant articles
                for the user's error from the list below. Use ONLY articles from this list.
                Return only the titles and links, one per line.

                ARTICLES:
                """ + String.join("\n", KNOWLEDGE_BASE), error);
    }

    /** Agent 3: account lookup. The record comes from the pretend database. */
    public String lookupAccount(String input) {
        String id = firstMatch("\\d{3,}", input);
        String record = id == null ? null : CUSTOMERS.get(id);
        if (record == null) {
            return "No customer found for input: " + input + ". Try 48213 or 51007.";
        }
        return llm.ask("""
                You are an account lookup agent. Using ONLY the record given,
                reply in one short sentence stating the plan, region and support tier.""",
                "Customer ID " + id + " record: " + record);
    }

    /** Agent 4: password reset. The reset itself is simulated; the AI writes the email. */
    public String resetPassword(String input) {
        String email = firstMatch("[\\w.+-]+@[\\w.-]+\\.[a-zA-Z]{2,}", input);
        if (email == null) {
            return "No email address found in the request.";
        }
        String body = llm.ask("""
                You are a password reset agent. Write a short, friendly email (max 4 lines)
                telling the user that a password reset link is included. Use the placeholder
                [RESET_LINK] for the link. Do not add anything else.""", "User email: " + email);
        return "[SIMULATED] Reset link generated and email sent to " + email + "\n\n" + body;
    }

    /** Agent 5: summarization. */
    public String summarize(String thread) {
        return llm.ask("""
                You are a summarization agent. Summarize the support ticket thread in exactly
                5 bullet points, in this order: issue, steps tried, current status, owner,
                next action. If something is not mentioned, write 'not mentioned'.""", thread);
    }

    private static String firstMatch(String regex, String text) {
        Matcher m = Pattern.compile(regex).matcher(text == null ? "" : text);
        return m.find() ? m.group() : null;
    }
}
