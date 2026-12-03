package com.example.support.knowledge;

import org.springframework.stereotype.Component;
import java.util.*;
import java.util.stream.Collectors;

/** Small, dependency-free demonstration retriever. Replace with an embedding-backed VectorStore for production. */
@Component
public class KnowledgeBase {
    public record Article(String id, String title, String text) {}
    private final List<Article> articles = List.of(
        new Article("KB-101", "Refund policy", "Refund eligibility depends on the product and payment status. A duplicate payment should be reviewed by billing support. This assistant can explain the policy but cannot issue refunds."),
        new Article("KB-102", "Ticket status", "Customers can ask support for ticket status using the ticket ID. Example ticket TCK-1001 is currently OPEN and assigned to the Application Support team. Expected first response: within 4 business hours."),
        new Article("KB-103", "Login troubleshooting", "If login fails, verify the registered email, reset the password, and check the service status page. Never share passwords or one-time passcodes with support."),
        new Article("KB-104", "Escalation policy", "Production outages affecting multiple regions are high priority. Provide the incident ID, affected regions, start time, and business impact. The on-call team should be paged by an authorized operator."),
        new Article("KB-105", "Privacy policy", "Do not request or expose full payment card numbers, passwords, authentication codes, or unnecessary personal data. Verify customer identity through approved authenticated channels.")
    );

 // Search the knowledge base using keywords from the user's question.
 // Calculate a matching score for each article.
 // Filter out articles with no matches, sort by highest score,
 // and return only the top matching articles.
 public List<Article> search(String question, int limit) {

     // Convert the question to lowercase, split it into keywords,
     // remove words with 2 or fewer characters, and store them in a Set.
     Set<String> terms = Arrays.stream(
             question.toLowerCase(Locale.ROOT).split("[^a-z0-9-]+"))
             .filter(t -> t.length() > 2)
             .collect(Collectors.toSet());

     // Calculate the score for each article based on matching keywords.
     return articles.stream()
             .map(a -> Map.entry(a, score(a, terms)))

             // Keep only articles with at least one matching keyword.
             .filter(e -> e.getValue() > 0)

             // Sort articles by highest matching score first.
             .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))

             // Return only the requested number of top articles.
             .limit(limit)

             // Extract articles without their scores and return as a List.
             .map(Map.Entry::getKey)
             .toList();
 }

 // Calculate how many search keywords are present in the article.
 private int score(Article a, Set<String> terms) {

     // Combine the article title and content into one lowercase String.
     String corpus = (a.title() + " " + a.text()).toLowerCase(Locale.ROOT);

     // Initially, no keywords are matched.
     int score = 0;

     // Check each keyword and increase the score when it is found.
     for (String term : terms)
         if (corpus.contains(term)) score++;

     // Return the total number of matching keywords.
     return score;
 }
}
