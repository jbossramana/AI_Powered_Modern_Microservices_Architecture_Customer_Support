# Concepts: Spring AI Advisors, RAG, Memory, Tools and Guardrails

## 1. The customer-support example

Aria is a sample customer-support assistant. The application accepts a question, checks it, transforms it, enriches it with conversation history and retrieved policy context, optionally executes a tool, checks the generated answer, and returns JSON.

This project is deliberately a teaching example. It does not connect to real customers, payments, orders or tickets.

## 2. What is a Spring AI Advisor?

An Advisor is a reusable component in the Spring AI `ChatClient` processing chain. It can inspect or change the request before the model call, inspect or change the response afterward, or control whether the next part of the chain runs.

The order matters: changes made by one advisor are visible to later advisors. Advisors are a mechanism; they do not automatically guarantee safety, correctness or authorization.

## 3. Advisors and related mechanisms demonstrated here

| Advisor / mechanism | Purpose | Aria example |
|---|---|---|
| `SimpleLoggerAdvisor` | Logging and diagnostics | Observe ChatClient request/response activity |
| `MessageChatMemoryAdvisor` | Conversation history | Remember previous turns for a conversation ID |
| `QuestionAnswerAdvisor` | Basic RAG | Retrieve refund, duplicate-payment and account-access policy snippets |
| `ToolCallingAdvisor` | Coordinate tool calls | Run a ticket lookup tool and feed its result back to the model |
| Request transformation | Normalize/augment the prompt | Trim and collapse whitespace before calling ChatClient |
| Custom policy checks | Allow or block based on application rules | Input check before the model and output check before HTTP response |

`ToolCallingAdvisor` is auto-registered by ChatClient unless disabled. The sample exposes a tool but does not add a duplicate tool-calling advisor.

## 4. Logging and observability — `SimpleLoggerAdvisor`

`SimpleLoggerAdvisor` logs ChatClient request and response information. The sample configures it in `ChatClientConfig` and enables advisor DEBUG logging in `application.yml`.

Logging is useful for debugging and tracing the flow. It is not a security filter. Full prompts and completions can contain customer data, so production systems should redact or avoid sensitive content.

Spring AI also integrates with the broader observability stack for metrics and tracing; those capabilities are separate from simply printing prompt/response details.

## 5. Conversation history — `MessageChatMemoryAdvisor`

A chat model call is stateless unless earlier messages are sent again. `MessageChatMemoryAdvisor` retrieves messages for a conversation and adds them to the prompt, then stores the current exchange.

In this example:

- `MessageWindowChatMemory` keeps a bounded in-memory window.
- The request's `X-Conversation-Id` header identifies the conversation.
- The controller passes that value using `ChatMemory.CONVERSATION_ID`.
- Reusing the same ID allows the assistant to refer to previous turns.

The memory is lost when the app restarts. Do not use a caller-controlled conversation ID as an authorization mechanism; ownership and access must be checked by the backend.

## 6. Retrieval-Augmented Generation — `QuestionAnswerAdvisor`

RAG gives the model relevant information from a knowledge source at request time:

1. The application stores policy documents in a vector store.
2. The user's question is embedded as a vector.
3. Similar policy documents are retrieved.
4. `QuestionAnswerAdvisor` adds retrieved text to the model request.
5. The model generates an answer grounded in that context.

The example seeds an in-memory `SimpleVectorStore` with short support policies. Ollama's `nomic-embed-text` model creates embeddings.

RAG is useful for policy and knowledge questions. It is not a substitute for a transactional lookup: a refund policy document cannot prove that a particular customer was refunded. Use an authorized backend tool for live facts.

## 7. Prompt/request transformation

An advisor can transform a request as part of the chain. This sample demonstrates a simple application-side transformation before the advisor chain: it trims the question and collapses repeated whitespace. This makes the transformation visible to beginners without hiding it inside a custom advisor implementation.

More advanced transformations can rewrite a query, add trusted context, classify intent, or map application metadata into prompt variables. Preserve the original user meaning and avoid treating untrusted user text as system instructions.

## 8. Tool-calling coordination — `ToolCallingAdvisor`

A tool is an application function the model can request. `SupportTools.getTicketStatus` returns one of two hard-coded sample ticket records.

The normal flow is:

```text
User question
   |
   v
LLM decides it needs a tool
   |
   v
ToolCallingAdvisor executes the selected tool
   |
   v
Tool result is added to the conversation for this turn
   |
   v
LLM reads the result and produces a final answer
```

Spring AI 2.0's `ToolCallingAdvisor` manages the tool loop and intermediate conversation history. It is auto-registered by ChatClient by default. A model may still choose not to call a tool; tool availability does not force tool use.

Every real tool must validate inputs, authenticate/authorize the caller, enforce business rules, and audit sensitive actions. A model-generated tool request is not proof of permission.

## 9. Custom policy checks

The sample retains explicit before/after checks:

```java
inputGuardrail.validate(request.question());
// ChatClient call
String safeAnswer = outputGuardrail.validateAndSanitize(rawAnswer);
```

The input check rejects blank/oversized questions and a few exact prompt-injection phrases. The output check blocks an email-like pattern. These checks are deliberately simple demonstrations, not production-grade moderation or PII detection.

A custom advisor can also enforce a policy inside the ChatClient chain. It must be implemented against the advisor API for the exact Spring AI version and must produce a valid refusal response when it blocks a call. Keep identity and authorization checks in trusted backend code.

## 10. Advisor chain and execution order

The configured advisors are registered with `defaultAdvisors(...)`. Lower advisor order values execute earlier. The tool-calling advisor is automatically included by ChatClient; it manages its recursive model/tool/model loop. Exact order can matter when combining memory and tools, especially if a memory advisor is intentionally placed inside the tool loop.

## 11. When to choose each pattern

- Use a logger/observability approach to diagnose requests and latency; protect sensitive data.
- Use chat memory when the next turn needs previous conversation context.
- Use RAG when answers need trusted reference documents that are not part of the model's training data.
- Use request transformation to normalize, enrich or rewrite input before model execution.
- Use tool calling when the model needs current information or a controlled application action.
- Use policy checks to block disallowed inputs/outputs and enforce application rules.

These patterns complement one another. None replaces backend authorization or verification of business facts.

## 12. Limitations of this demo

- Chat memory and vector storage are in-memory and disappear on restart.
- Knowledge documents and ticket records are sample data.
- The input matcher and email regex are not comprehensive security controls.
- No authentication, authorization, database, ticketing integration, payment integration or human approval workflow is included.
- Tool selection and response quality depend on the local model.

## 13. Official references

- ChatClient: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Advisors: https://docs.spring.io/spring-ai/reference/api/advisors.html
- Chat memory: https://docs.spring.io/spring-ai/reference/api/chat-memory.html
- RAG: https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html
- Tool calling: https://docs.spring.io/spring-ai/reference/api/tools.html
