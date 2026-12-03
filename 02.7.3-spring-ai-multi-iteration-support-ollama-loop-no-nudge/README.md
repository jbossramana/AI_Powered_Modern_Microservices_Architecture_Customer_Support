# Spring AI Multi-Iteration Customer Support Agent (Ollama llama3.2:latest)

Complete Maven project using **Java 21**, **Spring Boot 4.1.0**, **Spring AI 2.0.2**, and local **Ollama (`llama3.2:latest`)** demonstrating sequential multi-iteration tool calling via `ToolCallingManager`.

## Setup & Run (Windows CMD)

1. Ensure Ollama is running locally with `llama3.2:latest`:
   ```cmd
   ollama run llama3.2:latest
   ```

2. Run the Spring Boot application:
   ```cmd
   mvn spring-boot:run
   ```

3. Test with `curl` in another Windows CMD window:
   ```cmd
   curl -X POST http://localhost:8080/api/support/chat -H "Content-Type: text/plain" -d "Check the status of the latest order for alice@example.com. If there is an issue, verify payment and open a support ticket."
   ```
