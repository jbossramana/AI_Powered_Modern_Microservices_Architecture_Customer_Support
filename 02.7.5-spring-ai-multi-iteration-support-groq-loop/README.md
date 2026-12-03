# Spring AI Multi-Iteration Customer Support Agent (Groq)

Complete Maven project using **Java 21**, **Spring Boot 4.1.0**, **Spring AI 2.0.2**, and **Groq** (`openai/gpt-oss-120b`) demonstrating sequential multi-iteration tool calling via `ToolCallingManager`.

## Project Structure

```text
spring-ai-groq-multi-iteration-support/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/support/
    │   ├── SupportApplication.java
    │   ├── controller/
    │   │   └── CustomerSupportController.java
    │   ├── service/
    │   │   └── CustomerSupportService.java
    │   └── tools/
    │       └── CustomerSupportTools.java
    └── resources/
        └── application.yml
```

## Setup & Run (Windows CMD)

1. Set your Groq API key:
   ```cmd
   set GROQ_API_KEY=gsk_your_actual_groq_api_key
   ```

2. Run the application:
   ```cmd
   mvn spring-boot:run
   ```

3. Test with `curl` in another Windows CMD window:
   ```cmd
   curl -X POST http://localhost:8080/api/support/chat -H "Content-Type: text/plain" -d "Check the status of the latest order for alice@example.com. If there is an issue, verify payment and open a support ticket."
   ```

## Note on Groq Model ID
Groq retired `llama-3.3-70b-versatile` in August 2026 and recommends `openai/gpt-oss-120b` (or `openai/gpt-oss-20b` / `qwen/qwen3.6-27b`) for tool-calling workloads. You can override the model in `src/main/resources/application.yml`.
