# Spring AI + Spring Boot + Ollama: Automatic and Manual Tool-Calling Loops

This project demonstrates two ways to implement tool-using agent behaviour with Spring AI:

1. **Automatic loop** — `ChatClient` with registered tools. Spring AI's `ToolCallingAdvisor` manages repeated model/tool/model calls.
2. **Manual loop** — `ChatModel` plus `ToolCallingManager`. Application code controls the loop and can inspect each iteration.

Both approaches use the same read-only billing tools and the same Ollama model.

## Technology stack

- Java 21
- Spring Boot 4.1.0
- Spring AI 2.0.2
- Ollama
- Model: `qwen2.5:7b`

> Version note: Spring AI 2.x no longer runs an automatic tool-execution loop inside `ChatModel.call()`. The automatic example uses `ChatClient` and its `ToolCallingAdvisor`. The manual example uses `ChatModel.call()` and explicitly executes tool calls through `ToolCallingManager`.

## Business scenario

A customer reports a possible duplicate subscription payment:

- Customer ID: `C1001`
- Subscription ID: `SUB1001`

The demo billing tool returns two successful payments, TX101 and TX102, each for 5000. The agent then checks refund eligibility for the suspected duplicate.

**Safety boundary:** The tools in this project are read-only. They can investigate and check eligibility, but cannot approve or execute a refund. An authorized billing employee must approve it.

## Project structure

```text
spring-ai-agentic-tool-loop
├── pom.xml
├── README.md
└── src
    └── main
        ├── java/com/example/agent
        │   ├── AgentApplication.java
        │   ├── controller/AgentController.java
        │   ├── service/
        │   │   ├── AutomaticCustomerSupportAgent.java
        │   │   └── ManualCustomerSupportAgent.java
        │   └── tools/BillingTools.java
        └── resources/application.yml
```

## 1. Start Ollama

Install Ollama, then run these commands in Windows Command Prompt:

```cmd
ollama pull qwen2.5:7b
ollama serve
```

If Ollama is already running as a background service, the second command may not be necessary.

Check the model:

```cmd
ollama list
```

The application expects Ollama at `http://localhost:11434`. Change `application.yml` if your Ollama server uses another address or model.

## 2. Run the application

From the project directory:

```cmd
mvn clean spring-boot:run
```

The application starts on port 8080.

## 3. Test automatic tool calling

Windows CMD:

```cmd
curl -X POST http://localhost:8080/api/agent/automatic ^
  -H "Content-Type: application/json" ^
  -d "{\"message\":\"I think I was charged twice. Investigate customer C1001 and subscription SUB1001. Check whether the suspected duplicate is eligible for a refund.\"}"
```

PowerShell:

```powershell
$body = @{
  message = "I think I was charged twice. Investigate customer C1001 and subscription SUB1001. Check whether the suspected duplicate is eligible for a refund."
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/agent/automatic" `
  -ContentType "application/json" `
  -Body $body
```

In this approach, the application calls `chatClient.prompt().tools(...).call()`. Spring AI's tool-calling advisor detects tool calls, executes the tools, adds results to the conversation and calls the model again until the model returns a normal response.

## 4. Test manual tool calling

Windows CMD:

```cmd
curl -X POST http://localhost:8080/api/agent/manual ^
  -H "Content-Type: application/json" ^
  -d "{\"message\":\"I think I was charged twice. Investigate customer C1001 and subscription SUB1001. Check whether the suspected duplicate is eligible for a refund.\"}"
```

PowerShell:

```powershell
$body = @{
  message = "I think I was charged twice. Investigate customer C1001 and subscription SUB1001. Check whether the suspected duplicate is eligible for a refund."
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/agent/manual" `
  -ContentType "application/json" `
  -Body $body
```

In this approach, the application:

1. Calls `chatModel.call(prompt)`.
2. Checks `response.hasToolCalls()`.
3. Executes requested tools using `toolCallingManager.executeToolCalls(prompt, response)`.
4. Builds the next prompt from `result.conversationHistory()`.
5. Calls the model again.
6. Repeats until there are no tool calls or the maximum iteration count is reached.

The manual implementation has a maximum of five tool-calling rounds.

## 5. Compare the implementations

| Area | Automatic | Manual |
|---|---|---|
| Main API | `ChatClient` | `ChatModel` |
| Tool loop | Spring AI advisor | Application `while` loop |
| Tool execution | Framework-managed | Explicit `ToolCallingManager` call |
| Iteration visibility | Less direct | Each round is visible in application code |
| Custom checks between rounds | Less direct | Easy to add |
| Boilerplate | Less | More |

Neither approach is inherently more agentic. Both can exhibit agentic behaviour when the model reasons about a goal, chooses tools, observes results and decides what to do next. Manual control is useful when the enterprise application needs checkpoints, policy enforcement, audit events or human approval between steps.

## 6. Where to study the code

- `BillingTools.java` — tool definitions and simulated business results.
- `AutomaticCustomerSupportAgent.java` — automatic tool-calling loop.
- `ManualCustomerSupportAgent.java` — explicit application-controlled loop.
- `AgentController.java` — REST endpoints for both approaches.
- `application.yml` — Ollama connection and model configuration.

## 7. Production considerations

This is a teaching example with simulated billing data. Before production use:

- Replace demo data with authenticated billing-service calls.
- Validate and authorize customer and subscription identifiers.
- Enforce tenant isolation and data-access policies.
- Add request timeouts, retries, rate limits and observability.
- Record tool calls and outcomes in an audit trail.
- Keep sensitive operations behind deterministic business authorization.
- Require explicit approval before any refund execution.
- Do not rely on the LLM as the authority for business permissions.

## Official Spring AI references

- [Spring AI Tool Calling](https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/tools.html)
- [Spring AI ChatModel Tool Calling](https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/tools/chatmodel-tool-calling.html)
- [Spring AI Upgrade Notes](https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/upgrade-notes.html)

The source code is provided as a learning example. Maven compilation and execution have not been verified in this environment; check the selected Spring Boot and Spring AI artifacts against your configured Maven repositories.
