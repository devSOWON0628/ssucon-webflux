# Ssucon Webflux

이 프로젝트는 Spring Webflux 기반의 AI 서비스 연동 애플리케이션입니다. 다양한 LLM(Large Language Model) API (OpenAI, Gemini, AWS Bedrock)와의 스트리밍 연동을 지원하며, Webflux의 비동기 및 논블로킹 특성을 활용합니다.

## 🚀 주요 기능

*   **다양한 LLM 연동**: OpenAI, Google Gemini, AWS Bedrock (Claude, Llama) API 연동
*   **스트리밍 지원**: Webflux를 이용한 LLM 응답 스트리밍 처리

## 🛠️ 기술 스택

*   **백엔드**: Spring Webflux, Project Reactor
*   **언어**: Java 17+
*   **빌드**: Gradle
*   **API 문서**: Springdoc OpenAPI (Swagger)
*   **클라우드**: AWS SDK for Bedrock


## 🧭 AiServicePort와 구현체 구조

아래 다이어그램은 `AiServicePort` 인터페이스와 구현하는 추상 클래스, 실제 구현체들의 상속/구현 관계를 나타냅니다.

```mermaid
classDiagram
    direction TB

    class AiServicePort {
      <<interface>>
      +Flux~String~ streamChat(String prompt)
      +String getName()
    }

    class AbstractApiAiAdapter {
      <<abstract>>
      - WebClient webClient
      - ObjectMapper objectMapper
    }

    class AbstractBedrockAiAdapter {
      <<abstract>>
      - BedrockRuntimeAsyncClient bedrockClient
      - ObjectMapper objectMapper
      +Flux~String~ streamChat(String prompt)
      #InvokeModelWithResponseStreamRequest createRequest(String prompt)
      #Mono~String~ parseAndExtractText(String jsonChunk)
      #String createJsonRequest(String prompt)
    }

    class OpenAiApiAiAdapter
    class GeminiApiAiAdapter

    class BedrockClaudeAiAdapter {
    }

    class BedrockLlamaAiAdapter

    AiServicePort <|.. AbstractApiAiAdapter
    AiServicePort <|.. AbstractBedrockAiAdapter

    AbstractApiAiAdapter <|-- OpenAiApiAiAdapter
    AbstractApiAiAdapter <|-- GeminiApiAiAdapter

    AbstractBedrockAiAdapter <|-- BedrockClaudeAiAdapter
    AbstractBedrockAiAdapter <|-- BedrockLlamaAiAdapter

    BedrockClaudeAiAdapter ..> BedrockClaudeStreamResponse : parses
```

## ⚙️ 설정 및 실행

1.  **API 키 및 AWS 자격 증명 설정**: `src/main/resources/application.yaml` 파일에 각 AI 서비스의 API 키 및 AWS 자격 증명을 설정합니다.

    ```yaml
    ai:
      openai:
        api-key: <YOUR_OPENAI_API_KEY>
        base-url: https://api.openai.com/v1
        model-name: gpt-4o

      gemini:
        api-key: <YOUR_GEMINI_API_KEY>
        base-url: https://generativelanguage.googleapis.com/v1beta
        model-name: gemini-2.5-flash-lite
      bedrock:
        claude:
          model-id: anthropic.claude-3-sonnet-20240229-v1:0
        llama:
          model-id: meta.llama3-70b-instruct-v1:0
    aws:
      access-key: <YOUR_AWS_ACCESS_KEY>
      secret-key: <YOUR_AWS_SECRET_KEY>
    ```

2.  **애플리케이션 실행**:

    ```bash
    ./gradlew bootRun
    ```

## 🌐 API 사용법

애플리케이션 실행 후, `/swagger-ui.html` 경로에서 Swagger UI에 접근하여 API를 테스트할 수 있습니다.

**예시 API 엔드포인트**: `GET /api/chat/stream`

**cURL 예시**:

```bash
curl --location \
  --request GET 'http://localhost:8080/api/chat/stream' \
  --header 'Accept: text/event-stream' \
  --get \
  --data-urlencode 'provider=bedrock-llama' \
  --data-urlencode 'prompt=한국의 수도는?'
```
