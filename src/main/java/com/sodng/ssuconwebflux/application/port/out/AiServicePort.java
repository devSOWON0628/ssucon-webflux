package com.sodng.ssuconwebflux.application.port.out;

import reactor.core.publisher.Flux;

/**
 * AI 서비스 인터페이스
 * OpenAI와 Gemini 같은 다양한 AI 제공자와의 상호작용을 위한 공통 계약을 정의합니다.
 * 전략 패턴의 핵심 부분으로, 각 AI 서비스는 이 인터페이스를 구현합니다.
 */
public interface AiServicePort {

    /**
     * 주어진 프롬프트에 대해 AI 모델로부터 스트리밍 응답을 받습니다.
     * WebFlux의 Flux를 사용하여 비동기 및 논블로킹 스트리밍을 지원합니다.
     *
     * @param prompt 사용자 입력 프롬프트
     * @return AI 모델로부터의 응답을 나타내는 문자열 Flux (Server-Sent Events에 적합)
     */
    Flux<String> streamChat(String prompt);

    /**
     * 현재 AI 서비스의 이름을 반환합니다.
     * 서비스 팩토리에서 특정 구현체를 식별하는 데 사용됩니다.
     *
     * @return AI 서비스의 이름 (예: "openai", "gemini")
     */
    String getName();
}