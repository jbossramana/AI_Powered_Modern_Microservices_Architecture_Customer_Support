# Nudging in Agentic Tool-Calling Loops

## What Is a Nudge?

In an agentic LLM loop, a **nudge** is a corrective follow-up message (`UserMessage`) programmatically injected into the conversation history when the model stops calling tools prematurely or outputs malformed tool calls instead of completing a multi-step task.

```java
conversation.add(new AssistantMessage(text));
conversation.add(new UserMessage(
    "Continue. Do not output JSON text—invoke the next required tool function now using the IDs returned above."
));
```

---

## Why Nudging Is Needed

In a standard agentic `while` loop, the application relies on the LLM to decide whether to **invoke another tool** (`response.hasToolCalls() == true`) or **conclude with a final response** (`response.hasToolCalls() == false`). Smaller local models (such as `llama3.2:latest`, 3B parameters) frequently break this contract after the first tool execution for three main reasons:

* **Premature Termination (Early Stopping):** After receiving the output of Tool 1 (for example, `customerId: "CUST-101"`), a lightweight model often treats that single piece of data as sufficient to answer the user, abandoning subsequent steps in the workflow.
* **Format Degradation (Plain-Text JSON Leak):** On turn 2 or 3, smaller models can lose their structured tool-calling formatting and print raw JSON as plain text (such as `{"name": "getLatestOrderByCustomerId", ...}`) instead of emitting a native `ToolCall` object. Because `response.hasToolCalls()` evaluates to `false`, the loop exits early.
* **Context & Attention Drift:** As `ToolResponseMessage` payloads accumulate in the conversation history, smaller models tend to focus on the most recent tool output while losing track of multi-step instructions defined in the initial `SystemMessage`.

---

## Design Notes & Best Practices

* **Bound Nudges with a Counter (`MAX_NUDGES`):** Always cap the number of nudges (e.g., `nudgeCount < 3`) alongside `MAX_ITERATIONS`. Without an upper bound, a model that refuses or fails to call tools can enter an infinite retry loop.
* **Maintain Strict Role Alternation:** When injecting a nudge into the conversation list, append the model's incomplete `AssistantMessage` first, followed by the corrective `UserMessage`. Preserving `user` $\rightarrow$ `assistant` $\rightarrow$ `user` alternation avoids chat-template formatting errors in local inference engines like Ollama.
* **Use Specific, Corrective Prompts:** Rather than generic prompts like `"Continue"`, specify both what to avoid and what action to take next (e.g., *"Do not output JSON text—invoke the next required tool function using the IDs returned above."*).
* **Treat Nudging as a Guardrail, Not a Workflow Engine:** Nudging is an effective recovery mechanism for lightweight local models in resource-constrained or development setups. For production systems requiring guaranteed multi-step execution:
  * Prefer models with stronger native multi-turn tool-calling reliability (e.g., `qwen2.5:7b` locally or larger hosted models).
  * Use explicit workflow/graph orchestration when step ordering must be strictly deterministic rather than purely autonomous.