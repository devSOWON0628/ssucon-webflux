package com.sodng.ssuconwebflux.infrastructure.adapter.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import lombok.Getter;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

/**
 * AI 서비스의 추상 기본 클래스.
 * 모든 AI 서비스 구현체들이 공유하는 WebClient 및 ObjectMapper 인스턴스를 관리합니다.
 * 전략 패턴의 공통 로직을 캡슐화하여 코드 중복을 줄이고 유지보수성을 높입니다.
 */
@Getter // Lombok을 사용하여 getter 메서드를 자동으로 생성합니다.
public abstract class AbstractAiAdapter implements AiServicePort {

    protected final WebClient webClient;
    protected final ObjectMapper objectMapper;

    /**
     * 추상 서비스의 생성자.
     * WebClient.Builder를 주입받아 WebClient 인스턴스를 초기화하고,
     * ObjectMapper를 생성하여 JSON 파싱에 사용합니다.
     *
     * @param webClientBuilder WebClient를 빌드하기 위한 빌더
     * @param baseUrl AI API의 기본 URL
     */
    public AbstractAiAdapter(WebClient.Builder webClientBuilder, String baseUrl) {
        this.objectMapper = new ObjectMapper();
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
    }

    public AbstractAiAdapter(WebClient.Builder webClientBuilder, String baseUrl, String apiKey) {
        this.objectMapper = new ObjectMapper();
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey) // ✨ 여기서 기본 헤더 설정
                .build();
    }

    /**
     * 주어진 프롬프트에 대해 AI 모델로부터 스트리밍 응답을 받습니다.
     * 이 메서드는 각 구체적인 AI 서비스 구현체에서 반드시 오버라이드해야 합니다.
     *
     * @param prompt 사용자 입력 프롬프트
     * @return AI 모델로부터의 응답을 나타내는 문자열 Flux
     */
    @Override
    public abstract Flux<String> streamChat(String prompt);

    /**
     * 현재 AI 서비스의 이름을 반환합니다.
     * 이 메서드는 각 구체적인 AI 서비스 구현체에서 반드시 오버라이드해야 합니다.
     *
     * @return AI 서비스의 이름 (예: "openai", "gemini")
     */
    @Override
    public abstract String getName();
}