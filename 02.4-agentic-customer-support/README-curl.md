# Agentic Customer Support — Spring Boot + Spring AI + Ollama

This sample demonstrates a customer-facing AI agent that can investigate duplicate payments and check refund eligibility. **It cannot create, approve, or execute a refund.**

## Technology

- Java 21
- Spring Boot 4.1.0
- Spring AI 2.0.2
- Ollama (`qwen2.5:7b` by default)
- Maven

## 1. Pull the model

```bash
ollama pull qwen2.5:7b
```

Ensure Ollama is running at `http://localhost:11434`.

## 2. Run the application

```bash
mvn spring-boot:run
```

The REST API listens on port `8080`.

## 3. Test using Windows CMD

```bat
curl -X POST http://localhost:8080/api/agent/chat ^
-H "Content-Type: application/json" ^
-d "{\"message\":\"I paid twice for subscription SUB1001. My customer ID is C1001. Please investigate the duplicate payment and tell me whether it is eligible for a refund.\"}"
```

PowerShell:

```powershell
$body = @{
  message = "I paid twice for subscription SUB1001. My customer ID is C1001. Please investigate the duplicate payment and tell me whether it is eligible for a refund."
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8080/api/agent/chat" `
  -Method Post -ContentType "application/json" -Body $body
```

## 4. Agent tools

`BillingTools` exposes only two read-only tools to the customer-facing agent:

1. `checkDuplicatePayment(customerId, subscriptionId)` — retrieves transaction details.
2. `checkRefundEligibility(customerId, transactionId, amount)` — checks the demo refund policy.

There is deliberately **no `initiateRefund` tool** exposed to the customer-facing agent.

For demo data, customer `C1001` and subscription `SUB1001` have two successful transactions of 5000. The extra transaction is `TX102`. The demo policy reports it as eligible for human review.

## 5. Expected flow

1. Customer asks support to investigate a possible duplicate payment.
2. The LLM chooses `checkDuplicatePayment`.
3. If a duplicate is confirmed, the LLM chooses `checkRefundEligibility`.
4. The agent explains the result and states that an authorized billing employee must review and approve it.
5. A separate internal workflow (not implemented in this customer-facing demo) handles employee authorization, approval, and refund execution.

## 6. Why approval is separate

An LLM tool call is not business authorization. Refund eligibility is a policy decision; approval is an access-controlled business action; execution is a financial transaction.

In a production system:
- Authenticate the customer and enforce ownership of the customer/subscription IDs.
- Implement refund eligibility in a deterministic policy service.
- Expose approval only through a separate employee-facing API protected by role-based authorization.
- Require explicit approval, audit the approver and decision, and use idempotency keys.
- Execute the refund through a trusted payment/billing service only after approval.
- Never rely on prompt instructions alone as a security boundary.

## 7. Project layout

```text
src/main/java/com/example/agent/
  AgentApplication.java
  controller/AgentController.java
  service/CustomerSupportAgent.java
  tools/BillingTools.java
src/main/resources/application.yml
pom.xml
```

## Version note

The project uses the requested Spring Boot 4.1.0 and Spring AI 2.0.2 coordinates. Confirm those versions are available from your Maven repositories before building.
