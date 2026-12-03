# Concepts — Five AI Layers in an Enterprise Customer Support System

This document explains the concepts using one recurring business scenario:

> A customer says: “I was charged twice for my subscription. Please refund the duplicate payment.”

The purpose is to show how different techniques contribute different capabilities. They are complementary, not interchangeable.

---

## 1. Traditional Machine Learning — Predict

### Business question

What category does this ticket belong to, and how urgent is it?

### What happens

A supervised model learns from labelled examples. Each training record contains ticket text and a known label such as `BILLING`, `ORDER`, `TECHNICAL`, or `SECURITY`.

A Random Forest classifier predicts:

- Category: `BILLING`
- Priority: `HIGH`
- Confidence: a model score

### Why use traditional ML?

- Fast inference for high-volume classification.
- Predictable, bounded output labels.
- Can be evaluated using precision, recall, F1-score and confusion matrices.
- Useful when a labelled dataset exists and the task is well-defined.

### Limitations

- It does not reason like a general-purpose LLM.
- A tiny training set is not enough for production.
- Confidence is not a guarantee of correctness.
- Training data drift must be monitored.

### In this project

`ml-service/ml_classifier.py`

---

## 2. Deep Learning — Recognize patterns and meaning

Deep Learning uses neural networks with multiple layers. Transformer models are widely used for language understanding.

### Example capabilities

- Sentiment analysis: the customer is frustrated.
- Semantic embeddings: represent the ticket as a vector.
- Intent recognition: the customer wants a duplicate-payment refund.
- Similarity search: retrieve semantically related tickets even when wording differs.

### Embeddings

An embedding converts text into a vector of numbers:

`"charged twice for subscription"` → `[0.12, -0.23, 0.45, ...]`

Texts with similar meanings tend to have nearby vectors in the embedding space.

### Important distinction

An embedding model does not itself answer the customer. It creates representations that downstream retrieval or classification systems can use.

### In this project

`ml-service/deep_learning.py`

The example uses a pretrained sentiment model and sentence-transformer. The fallback mode is only a lightweight demonstration, not a substitute for a trained neural model.

---

## 3. Generative AI — Create

Generative AI produces new content based on instructions and context.

### Example

Input:
- Ticket: duplicate subscription charge.
- Category: BILLING.
- Priority: HIGH.
- Policy: duplicate transactions must be verified before refund.

Generated response:

“We understand your concern. We are checking the transactions and will update you once the duplicate charge is verified.”

### LLM

A Large Language Model is trained to generate and understand language. In this project, Llama 3.2 runs locally through Ollama.

### Prompt engineering

The system prompt establishes the assistant's role and constraints. The user prompt supplies the ticket and business context.

Good prompts should specify:
- Role and objective.
- Relevant facts.
- Policies and constraints.
- Expected output.
- What the model must not claim.

### Hallucination control

The LLM must not claim that a refund was completed unless the billing service confirms it. The application, not merely the prompt, must enforce this rule.

### In this project

Spring AI `ChatClient` calls Ollama using the configured Llama model.

---

## 4. RAG — Retrieval-Augmented Generation

RAG connects an LLM to external knowledge.

### Why RAG?

The LLM's pretrained knowledge is not the company's live refund policy, customer record or transaction ledger.

RAG retrieves relevant documents and supplies them as context to the LLM.

### Typical RAG pipeline

1. Collect policy documents and support knowledge.
2. Split documents into chunks.
3. Generate embeddings for each chunk.
4. Store vectors and metadata.
5. Embed the user's question.
6. Retrieve the most similar chunks.
7. Add retrieved content to the LLM prompt.
8. Generate an answer grounded in that content.

### RAG versus fine-tuning

- RAG supplies relevant external knowledge at query time.
- Fine-tuning changes model behaviour or adapts it using additional training.
- RAG is generally easier for frequently changing policies because documents can be updated without retraining the LLM.

### In this project

A small local policy corpus is embedded using Ollama's `nomic-embed-text` model and searched using cosine similarity. This is an educational in-memory RAG implementation.

---

## 5. AI Agents — Execute tasks using tools

An AI agent uses an LLM to interpret a goal, select tools and act on external systems.

### Example tools

- `checkDuplicatePayment(customerId, subscriptionId)`
- `getSubscription(subscriptionId)`
- `createRefundRequest(transactionId, amount)`
- `getOrderStatus(orderId)`

### Tool calling lifecycle

1. The model receives the user request and available tool descriptions.
2. The model decides whether a tool is needed.
3. The application executes the selected tool.
4. The tool result is returned to the model.
5. The model interprets the result and decides what to do next.

The tool implementation is ordinary application code. The LLM does not magically access the database or payment system.

### In this project

Spring AI `@Tool` methods expose Billing operations to the model.

---

## 6. MCP — Model Context Protocol

MCP is an open protocol for connecting AI applications to external tools and context providers.

### Main roles

- MCP Host: the AI application that coordinates the experience.
- MCP Client: the protocol client inside the host.
- MCP Server: exposes tools, resources and prompts.

### Example

A Billing MCP server could expose:

- `checkDuplicatePayment`
- `getTransaction`
- `createRefundRequest`

A support application can discover and invoke those tools through the MCP protocol.

### MCP versus a REST API

A REST API exposes application endpoints. MCP defines a standardized interaction model for AI clients to discover and call tools and access context.

A REST endpoint does not automatically become an MCP server just because an LLM calls it.

### In this project

The Billing service is a real Spring AI MCP Streamable-HTTP server. It exposes `checkDuplicatePayment` and `createRefundRequest` using `@McpTool`. The Support service connects with the Spring AI MCP client and passes the discovered `ToolCallbackProvider` to `ChatClient`. The REST endpoints are also retained for direct testing and deterministic workflow checks.

---

## 7. Agentic AI — Orchestrate

Agentic AI refers to systems that pursue a goal through a sequence of actions, decisions and feedback.

### Example goal

Resolve the customer's duplicate-payment complaint.

### Supervisor workflow

1. Receive the ticket.
2. Ask ML to predict category and priority.
3. Ask Deep Learning to analyse sentiment and meaning.
4. Retrieve the refund policy using RAG.
5. Ask an agent to inspect billing transactions.
6. Evaluate deterministic business rules.
7. Decide whether approval is required.
8. Create a refund request only when policy and approval permit.
9. Generate a customer response.
10. Update ticket state and audit the outcome.

### Agent versus Agentic AI

| AI Agent | Agentic AI |
|---|---|
| Performs a task using tools | Coordinates a goal-oriented workflow |
| May execute one or several steps | Manages a larger sequence of steps |
| Often focused on one domain | Can coordinate multiple agents and services |
| Example: Billing Agent | Example: Support Supervisor |

Not every multi-step program is autonomous agentic AI. A deterministic workflow with LLM calls is a useful controlled foundation. More autonomy should be introduced only where it adds value and can be governed safely.

---

## 8. Drools — Declarative business rules

Drools is a rule engine, not an AI model.

It evaluates explicit business rules such as:

- Security tickets must be escalated.
- Refunds above a threshold need manager approval.
- A duplicate payment must be verified before a refund request is approved.

### Why not ask an LLM to decide everything?

Business rules should be:
- Deterministic.
- Testable.
- Auditable.
- Version controlled.
- Enforced in application code.

An LLM can interpret a request and recommend an action, but the application must enforce authorization and policy.

### In this project

`support-service/src/main/resources/rules/TicketRules.drl` contains representative DRL rules. The runnable demo applies equivalent explicit Java checks; the DRL is provided as a reference for adding a KIE runtime module.

---

## 9. End-to-end example

### Input

“I was charged twice for my subscription. Please refund the duplicate payment.”

### Illustrative flow

| Step | Component | Result |
|---|---|---|
| 1 | ML | BILLING, HIGH |
| 2 | Deep Learning | NEGATIVE sentiment; semantic vector |
| 3 | RAG | Duplicate-payment policy retrieved |
| 4 | Generative AI | Draft empathetic response |
| 5 | Billing tool | Two matching transactions found |
| 6 | Business rules | Approval required |
| 7 | Agentic supervisor | Workflow routed to approval |
| 8 | Customer communication | Pending-verification response |

### Important safety boundary

A duplicate-payment signal is not enough to send money. Verify the ledger, transaction ownership, amount, settlement state, refund eligibility and idempotency. Require the appropriate approval. Keep a durable audit trail.

---

## 10. Key comparison for decision makers

| Capability | Core question | Output |
|---|---|---|
| Machine Learning | What is likely? | Prediction |
| Deep Learning | What patterns or meaning exist? | Representation / recognition |
| Generative AI | What should be created? | Text, code, summaries |
| AI Agents | What task can I execute? | Tool actions |
| Agentic AI | How do I achieve the overall goal? | Coordinated workflow |

Memory aid:

**Predict → Recognize → Create → Execute → Orchestrate**

The five layers do not have to be implemented in every application. Choose each capability only when it solves a real business problem.
