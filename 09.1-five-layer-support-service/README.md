# Enterprise Customer Support AI — Five AI Layers

A local-first reference project demonstrating a customer-support workflow across:

1. Traditional Machine Learning — ticket category and priority prediction.
2. Deep Learning — sentiment and semantic embeddings.
3. Generative AI — contextual customer responses using Ollama + Llama 3.2.
4. AI Agents — tool-using support agent that calls Billing tools.
5. Agentic AI — workflow supervisor coordinating analysis, verification, policy checks, response generation and escalation.

Supporting concepts: RAG, MCP-style tool boundary, Drools rule examples, Spring Boot microservices, H2 persistence and auditability.

> This is an educational reference implementation. Refund execution is deliberately simulated and requires approval. Do not connect it to a real payment processor without authentication, authorization, idempotency, audit, reconciliation and security review.

## Technology baseline

- Java 21
- Spring Boot 4.1.0
- Spring AI 2.0.2
- Ollama (`llama3.2:latest`)
- Python 3.11+
- FastAPI, scikit-learn, sentence-transformers, Transformers
- H2 database
- Maven

Spring AI 2.0.x is aligned with Spring Boot 4.1.x. The project uses the Spring AI Ollama starter and `ChatClient`.

## Architecture

```text
Customer / curl
      |
      v
Support API :8080
      |
      +--> ML service :8001
      |      +--> Random Forest: category + priority
      |      +--> Transformer: sentiment + sentence embedding
      |
      +--> RAG service
      |      +--> Ollama embeddings (`nomic-embed-text`)
      |      +--> local policy knowledge base
      |
      +--> Drools-style deterministic policy checks
      |
      +--> Spring AI ChatClient --> Ollama :11434
      |      +--> Llama 3.2 response generation
      |      +--> Billing tools (agent tool invocation)
      |
      +--> Supervisor workflow
             +--> verify duplicate payment
             +--> determine approval requirement
             +--> prepare response
             +--> route for human approval when needed

Billing MCP Server :8082
      +--> MCP Streamable HTTP endpoint (/mcp)
      +--> checkDuplicatePayment tool
      +--> createRefundRequest tool
      +--> REST endpoints for direct service testing
```

### Five-layer mapping

| Layer | What it does | Implementation |
|---|---|---|
| 1. Machine Learning | Predicts category and priority | Python RandomForestClassifier |
| 2. Deep Learning | Detects sentiment and represents meaning | Transformer sentiment model + sentence-transformer |
| 3. Generative AI | Writes a grounded response | Spring AI ChatClient + Ollama Llama 3.2 |
| 4. AI Agents | Uses tools to perform steps | Spring AI `@Tool` Billing tools |
| 5. Agentic AI | Coordinates the whole goal-oriented workflow | `SupportWorkflow` supervisor |

RAG is a grounding technique used by the Generative AI layer. MCP is a protocol for exposing tools across process boundaries; this starter project demonstrates Spring AI tool calling and a separate Billing API as a tool boundary. The Billing API is also exposed as an MCP server.

## 1. Prerequisites

Install:

- JDK 21
- Maven 3.9+
- Python 3.11+
- Ollama

Verify:

```bash
java -version
mvn -version
python --version
ollama --version
```

## 2. Download Ollama models

Start Ollama, then:

```bash
ollama pull llama3.2:latest
ollama pull nomic-embed-text
ollama list
```

Check Ollama:

```bash
curl http://localhost:11434/api/tags
```

Default configuration:

- Chat model: `llama3.2:latest`
- Embedding model: `nomic-embed-text`
- Ollama URL: `http://localhost:11434`

For a machine with limited RAM, choose a smaller supported chat model and change `OLLAMA_CHAT_MODEL`.

## 3. Start Python ML / DL service

Open a terminal:

```bash
cd ml-service
python -m venv .venv
```

Windows:

```bat
.venv\Scripts\activate
```

Linux/macOS:

```bash
source .venv/bin/activate
```

Install dependencies:

```bash
pip install -r requirements.txt
```

Start:

```bash
uvicorn app:app --host 0.0.0.0 --port 8001
```

The first run downloads pretrained transformer models. For a quick offline-only demo, set `ENABLE_TRANSFORMER=false`; sentiment/embedding then use clearly marked lightweight fallback logic.

Check:

```bash
curl http://localhost:8001/health
```

## 4. Start Billing service

Open another terminal:

```bash
cd billing-service
mvn spring-boot:run
```

Billing service starts on port `8082`. It contains sample customer `C1001`, subscription `SUB1001`, and two transactions that represent a possible duplicate.

Check:

```bash
curl http://localhost:8082/api/billing/customers/C1001/subscriptions/SUB1001/duplicate-check
```

The refund endpoint creates a **simulated refund request**, not a real payment refund.

## 5. Start Support service

Open another terminal:

```bash
cd support-service
mvn spring-boot:run
```

Support service starts on port `8080`.

Configuration can be overridden with environment variables:

Windows CMD:

```bat
set OLLAMA_BASE_URL=http://localhost:11434
set OLLAMA_CHAT_MODEL=llama3.2:latest
set OLLAMA_EMBEDDING_MODEL=nomic-embed-text
set ML_SERVICE_URL=http://localhost:8001
set BILLING_SERVICE_URL=http://localhost:8082
```

PowerShell:

```powershell
$env:OLLAMA_BASE_URL="http://localhost:11434"
$env:OLLAMA_CHAT_MODEL="llama3.2:latest"
$env:OLLAMA_EMBEDDING_MODEL="nomic-embed-text"
$env:ML_SERVICE_URL="http://localhost:8001"
$env:BILLING_SERVICE_URL="http://localhost:8082"
```

## 6. End-to-end test (Windows CMD)

```bat
curl -X POST http://localhost:8080/api/support/resolve ^
-H "Content-Type: application/json" ^
-d "{\"customerId\":\"C1001\",\"subscriptionId\":\"SUB1001\",\"ticket\":\"I was charged twice for my subscription. Please refund the duplicate payment.\",\"refundAmount\":4999}"
```

PowerShell equivalent:

```powershell
$body = @{
  customerId = "C1001"
  subscriptionId = "SUB1001"
  ticket = "I was charged twice for my subscription. Please refund the duplicate payment."
  refundAmount = 4999
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/support/resolve" `
  -ContentType "application/json" `
  -Body $body
```

Expected response shape (LLM wording and confidence values vary):

```json
{
  "ticketId": "generated-id",
  "category": "BILLING",
  "priority": "HIGH",
  "sentiment": "NEGATIVE",
  "ragContext": "...",
  "duplicatePayment": true,
  "refundStatus": "PENDING_APPROVAL",
  "humanApprovalRequired": true,
  "customerResponse": "We understand your concern..."
}
```

The duplicate is detected from seeded sample transactions. The workflow intentionally does not execute a refund automatically. It creates/returns a pending approval decision.

## 7. Other test commands

ML prediction:

```bash
curl -X POST http://localhost:8001/ml/classify ^
-H "Content-Type: application/json" ^
-d "{\"ticketText\":\"I was charged twice for my subscription\"}"
```

Deep-learning analysis:

```bash
curl -X POST http://localhost:8001/dl/analyze ^
-H "Content-Type: application/json" ^
-d "{\"ticketText\":\"I am very upset because I was charged twice\"}"
```

RAG retrieval:

```bash
curl.exe -G "http://localhost:8080/api/support/knowledge" --data-urlencode "question=duplicate payment refund"
```

Billing duplicate check:

```bash
curl http://localhost:8082/api/billing/customers/C1001/subscriptions/SUB1001/duplicate-check
```

Simulated refund request (approval-protected demo endpoint):

```bash
curl -X POST http://localhost:8082/api/billing/refunds ^
-H "Content-Type: application/json" ^
-d "{\"customerId\":\"C1001\",\"transactionId\":\"TX102\",\"amount\":4999,\"approvalReference\":\"DEMO-APPROVAL-001\"}"
```

## 8. Project modules

```text
customer-support-ai/
├── README.md
├── CONCEPTS.md
├── docker-compose.yml
├── ml-service/
│   ├── app.py
│   ├── ml_classifier.py
│   ├── deep_learning.py
│   └── requirements.txt
├── billing-service/
│   ├── pom.xml
│   └── src/main/...
└── support-service/
    ├── pom.xml
    └── src/main/...
```

## 9. Important implementation notes

- ML training data is intentionally tiny and illustrative. It is not production-quality training data.
- Transformer models download from Hugging Face on first use unless cached.
- Ollama must be running and the models must be pulled before invoking the LLM or embedding endpoints.
- The RAG index is built from local sample policy documents at startup. This demo uses in-memory retrieval and must be rebuilt on restart.
- The Billing API uses in-memory sample data for teaching. It is not a real ledger.
- The refund flow is approval-gated and simulated.
- Tool calling is not authorization. Every real tool must enforce identity, permissions, validation and audit independently.
- MCP is described in `CONCEPTS.md`; this project uses Spring AI `@Tool` and REST service boundaries to keep the local demo easy to run. To teach the wire protocol, add a Spring AI MCP server/client module as a separate exercise.
- Drools rules are supplied as a readable `.drl` reference. The running demo uses equivalent explicit Java policy checks; the DRL is not loaded by a KIE runtime in this starter. Add a compatible Drools/KIE runtime module when you want executable DRL rules.
- Do not expose the demo endpoints publicly.

## 10. Troubleshooting

### Ollama connection refused

```bash
ollama serve
ollama list
```

Check `OLLAMA_BASE_URL`.

### Model not found

```bash
ollama pull llama3.2:latest
ollama pull nomic-embed-text
```

### Python model download is slow

Set `ENABLE_TRANSFORMER=false` for the fallback demonstration, or pre-download models and retry.

### Port already in use

Change `server.port` in the relevant `application.yml` or stop the process using the port.

### Maven dependency resolution

Use Java 21 and Maven 3.9+. Run:

```bash
mvn -U clean package
```

## 11. Suggested learning sequence

1. Run only the ML endpoint and inspect its prediction.
2. Run the DL endpoint and inspect sentiment/embedding.
3. Run Ollama and test the response generator.
4. Inspect retrieved RAG context.
5. Invoke the Billing tool and inspect its result.
6. Run the supervisor workflow and trace the complete ticket lifecycle.
7. Extend the project with a real MCP server/client, Drools runtime, persistent vector store, security and human approval UI.


### MCP server/client details

The Billing service starts a Spring AI MCP Streamable-HTTP server on port 8082. It exposes:

- `checkDuplicatePayment`
- `createRefundRequest`

The Support service connects to it using:

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            billing-server:
              url: http://localhost:8082
```

The `/api/agent/billing-investigation` endpoint demonstrates an LLM selecting and invoking the remote MCP tool. The `/api/support/resolve` supervisor uses the Billing REST API for its deterministic, auditable duplicate-check step.

MCP tools are powerful capabilities. The demo server is intentionally local and has no authentication. Never expose it publicly without an authorization and network security layer.
