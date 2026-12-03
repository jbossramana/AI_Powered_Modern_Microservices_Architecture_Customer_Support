# Cloud Customer Support: AI Agents vs Agentic AI

A small **Spring Boot + Spring AI** project that runs a local **Ollama** model (**llama3.2**) so you can *see* the difference between an **AI agent** and **agentic AI** using the same cloud customer support examples from the Word guide.

| Idea from the guide | What it means here | Where it lives |
|---|---|---|
| **AI agent** | Does **one task** and stops | `SupportAgents.java`, endpoints under `/api/agent/...` |
| **Agentic AI** | Takes a **goal**, plans steps, calls tools, adapts | `AgenticOrchestrator.java`, endpoint `/api/agentic/solve` |
| Cloud systems (monitoring, billing, ticketing ...) | **Simulated** tools with fixed data, no real cloud needed | `SupportTools.java` |

> **In short:** AI agents complete tasks. Agentic AI runs the workflow toward an outcome.

---

## 1. What you need

| Tool | Version | Check with |
|---|---|---|
| Java JDK | 21 or newer | `java -version` |
| Maven | 3.9 or newer | `mvn -v` |
| Ollama | latest | `ollama --version` |
| curl | included in Windows 10/11 | `curl --version` |

About **4 GB of free disk** and **8 GB RAM** are recommended for llama3.2 (3B).

## 2. Set up Ollama and the model

Open **Command Prompt** and run:

```
ollama pull llama3.2
ollama run llama3.2 "Say hello in one line"
```

Ollama listens on `http://localhost:11434`. Check it:

```
curl http://localhost:11434
```

You should see `Ollama is running`. If not, start it with `ollama serve`.

## 3. Run the application

```
cd cloud-support-ai
mvn spring-boot:run
```

Wait for `Started CloudSupportApplication`. The server is on `http://localhost:8080`.

The first request after start is slower because the model is loaded into memory.

---

## 4. Using curl in Windows Command Prompt

Rules that make the commands work in **cmd**:

- Put the whole JSON in **double quotes** and escape each inner double quote as `\"`.
- Keep each command on **one line**.
- Do not use single quotes around JSON.
- In **PowerShell**, type `curl.exe` instead of `curl`.
- Responses are JSON on one line. `\n` inside a value means a new line.

Every command below follows this pattern:

```
curl -s -X POST http://localhost:8080/<path> -H "Content-Type: application/json" -d "{\"input\":\"<your text>\"}"
```

---

## 5. Part A: AI agent examples (one task each)

Each agent has **one input, one task, one output**. It does not plan or call anything else.

### A1. Ticket classification agent

```
curl -s -X POST http://localhost:8080/api/agent/classify -H "Content-Type: application/json" -d "{\"input\":\"My app in us-east-1 is returning 503 errors and my website is down\"}"
```

Guide prompt: *Classify this support ticket into one category ... Return only the category and a confidence score.*
Expected: something like `Outage | confidence 95`

### A2. Knowledge-retrieval agent

```
curl -s -X POST http://localhost:8080/api/agent/knowledge -H "Content-Type: application/json" -d "{\"input\":\"503 Service Unavailable on load balancer\"}"
```

Guide prompt: *Find the top 3 help-center articles that match this error ... Return titles and links only.*
The agent picks only from a small built-in help center, so it cannot invent links.

### A3. Account lookup agent

```
curl -s -X POST http://localhost:8080/api/agent/account -H "Content-Type: application/json" -d "{\"input\":\"Fetch the subscription plan, region, and support tier for customer ID 48213\"}"
```

Customers available: `48213` (Acme Corp) and `51007` (Globex Ltd).

### A4. Password reset agent

```
curl -s -X POST http://localhost:8080/api/agent/password-reset -H "Content-Type: application/json" -d "{\"input\":\"Reset the console password for user priya@acme.com\"}"
```

The reset is **simulated**. The model only writes the email text.

### A5. Summarization agent

```
curl -s -X POST http://localhost:8080/api/agent/summarize -H "Content-Type: application/json" -d "{\"input\":\"Customer: my app has been down since 9am. Agent: I restarted the instance. Customer: it is still failing. Agent: I am checking the logs. Status: open. Owner: Ravi. Next: engineering will review the deployment.\"}"
```

---

## 6. Part B: Agentic AI examples (a goal, many steps)

You give a **goal**. The system decides which tools to call, in what order, reads each result, adapts, and finishes with an answer.

All commands use:

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"<your goal>\"}"
```

`-m 300` allows up to 5 minutes because the model makes several calls.

### B1. Outage resolution

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"A customer reports their app in us-east-1 is returning 503 errors. Find the cause, fix it if it's within policy, keep the customer updated, and escalate to engineering if it isn't resolved.\"}"
```

What to look for: it checks status, finds affected customers, reads logs, tries a restart, **sees the restart FAILED, so it adapts and escalates**, then notifies the customer.

### B2. Billing dispute

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"Customer 48213 says they were overcharged this month. Investigate, and if the charge is wrong, issue a credit within my approval limit of 500 dollars and explain it to them.\"}"
```

What to look for: it compares the invoice with the contract (billed $740, expected $540), issues a $200 credit, and notifies the customer.

### B3. Proactive issue handling

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"Watch for customers hitting repeated API rate-limit errors. For each one, find the root cause, recommend a plan upgrade or code fix, and open a ticket only if they need human help.\"}"
```

What to look for: it lists the affected customers, analyses each one, and recommends a plan upgrade for one and a code fix for the other.

### B4. Customer onboarding

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"Onboard the new enterprise customer Acme Corp: set up their accounts, assign a support tier, grant access, schedule a kickoff call, and send a welcome pack. Flag anything blocked.\"}"
```

What to look for: the access step is **BLOCKED** (waiting for security approval). The final answer should **flag it** instead of pretending everything worked.

### B5. Security incident

```
curl -s -m 300 -X POST http://localhost:8080/api/agentic/solve -H "Content-Type: application/json" -d "{\"goal\":\"We got an alert about unusual logins on the account of customer 48213. Verify the activity, lock the account if it's suspicious, notify the customer, and open a security case with the evidence.\"}"
```

What to look for: it reads the login activity (14 logins from 3 countries), decides it is suspicious, locks the account, notifies the customer and opens the case.

### Reading an agentic response

The response shows every step so you can follow the reasoning:

```json
{
  "goal": "...",
  "steps": [
    { "number": 1, "thought": "Check service health first",
      "tool": "check_service_status", "args": {"region": "us-east-1"},
      "result": "Region us-east-1: load balancer DEGRADED ..." },
    { "number": 4, "thought": "Try an approved fix",
      "tool": "restart_instance", "args": {"instance": "i-0a1b"},
      "result": "FAILED: ... health check is still failing ..." },
    { "number": 5, "thought": "Fix failed, escalate",
      "tool": "escalate_to_engineering", "args": {"summary": "..."},
      "result": "Escalated to on-call engineering (P1) ..." }
  ],
  "finalAnswer": "..."
}
```

This is the **shape** of the output. The exact wording and the number of steps will differ on each run, because the model decides. The server console also prints each step as `Step 1: ...`.

---

## 7. Agent vs agentic: compare side by side

Run **A1** (classify) and **B1** (outage) with the same problem.

| | Agent (A1) | Agentic (B1) |
|---|---|---|
| You ask for | A task: classify | An outcome: resolve the outage |
| LLM calls | 1 | Several (one per step) |
| Systems touched | None | Monitoring, logs, instances, ticketing, engineering |
| When something fails | Nothing to fail, it just answers | Adapts: escalates and notifies |
| Result | `Outage \| confidence 95` | A full list of actions and a final summary |

---

## 8. Project structure

```
cloud-support-ai/
  pom.xml                          Spring Boot 3.4 + Spring AI 1.0 (Ollama starter)
  src/main/resources/application.properties
  src/main/java/com/example/support/
    CloudSupportApplication.java   Starts the app
    Llm.java                       Small wrapper around Spring AI ChatClient
    agent/SupportAgents.java       The 5 single-task AI agents
    agentic/SupportTools.java      Simulated monitoring, billing, ticketing ... tools
    agentic/AgenticOrchestrator.java   Plan -> act -> observe -> adapt loop
    web/AgentController.java       /api/agent/*
    web/AgenticController.java     /api/agentic/solve
    web/ApiError.java              Friendly error if Ollama is not running
```

### How the agentic loop works

1. The model receives the **goal**, the **list of tools** and the **history so far**.
2. It replies with one JSON step, such as `{"tool":"check_service_status","args":{"region":"us-east-1"}}`.
3. The app runs that tool and adds the result to the history.
4. The model plans again, adapting to what it saw.
5. It stops with `FINISH` and a summary (maximum 10 steps).

## 9. Configuration

`src/main/resources/application.properties`

| Property | Meaning |
|---|---|
| `spring.ai.ollama.base-url` | Where Ollama runs (`http://localhost:11434`) |
| `spring.ai.ollama.chat.options.model` | `llama3.2` |
| `spring.ai.ollama.chat.options.temperature` | `0.2` (lower means more consistent) |
| `spring.ai.ollama.init.pull-model-strategy` | `when_missing` downloads the model if it is not installed |

## 10. Troubleshooting

| Problem | Fix |
|---|---|
| `503` response with a hint about Ollama | Start Ollama (`ollama serve`) and run `ollama pull llama3.2` |
| `curl: (7) Failed to connect` | The Spring Boot app is not running. Run `mvn spring-boot:run` |
| `Invalid JSON` or `Bad Request` | A quote was not escaped. Use `\"` inside the JSON and double quotes outside |
| `Could not resolve host` or odd characters in PowerShell | Use `curl.exe` and run in Command Prompt |
| Very slow first answer | The model is loading. Wait, then try again |
| Agentic run stops early or looks odd | llama3.2 is a small model. Run the same command again, or try a larger model such as `llama3.1` in `application.properties` |
| Port 8080 already in use | Change `server.port` in `application.properties` |

## 11. Things to try

- Change a tool in `SupportTools.java` (for example make `restart_instance` succeed) and rerun **B1**. Watch the plan change.
- Lower the approval limit in the billing goal to 100 dollars and rerun **B2**. The credit is **DENIED** and routed for approval.
- Add a new tool and see whether the model starts using it.

> All cloud data, tools and customers in this project are **simulated** for learning.
