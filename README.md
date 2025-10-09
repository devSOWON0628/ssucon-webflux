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

## 📦 프로젝트 구조 (핵심)

이 프로젝트는 **헥사고날 아키텍처(Ports & Adapters)** 원칙을 따릅니다. 도메인 로직이 외부 기술로부터 독립적으로 유지되며, `Port` 인터페이스를 통해 외부 `Adapter`와 통신합니다.

*   **`application`**: 애플리케이션의 핵심 비즈니스 로직을 담당하는 계층입니다.
    *   `port.out.AiServicePort`: AI 서비스와의 통신을 위한 **아웃바운드 포트(Outbound Port)** 인터페이스를 정의합니다. `streamChat(String prompt)` 메서드를 통해 LLM 응답을 스트리밍으로 받습니다.
    *   `service.ChatApplicationService`: 채팅 관련 비즈니스 로직을 처리하며, `AiServicePort`를 통해 AI 서비스와 상호작용합니다.

*   **`infrastructure.adapter.ai`**: 외부 AI 서비스와의 실제 연동 로직을 구현하는 **어댑터(Adapter)** 계층입니다. `AiServicePort` 인터페이스의 구현체들입니다.
    *   `AiAdapterFactory`: 요청된 AI 공급자(OpenAI, Gemini, Bedrock 등)에 따라 적절한 `AiServicePort` 구현체(어댑터)를 제공합니다.
    *   `api.gemini.adapter.GeminiAiAdapter`: Gemini API 연동 구현체.
    *   `api.openai.adapter.OpenAiAiAdapter`: OpenAI API 연동 구현체.
    *   `bedrock.claude.adapter.BedrockClaudeAiAdapter`: AWS Bedrock Claude 모델 연동 구현체.
    *   `bedrock.llama.adapter.BedrockLlamaAiAdapter`: AWS Bedrock Llama 모델 연동 구현체.

*   **`presentation.controller.ChatRestController`**: 사용자 요청을 받아 `ChatApplicationService`를 호출하고 응답을 반환하는 **인바운드 어댑터(Inbound Adapter)** 역할을 하는 REST 컨트롤러입니다.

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