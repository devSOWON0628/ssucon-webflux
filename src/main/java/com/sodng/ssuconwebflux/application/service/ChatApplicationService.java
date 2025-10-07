package com.sodng.ssuconwebflux.application.service;

import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.AiAdapterFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * 채팅 애플리케이션 서비스.
 * 프레젠테이션 계층(컨트롤러)과 도메인/인프라 계층 사이의 중재자 역할을 합니다.
 * AI 서비스 어댑터를 사용하여 채팅 스트리밍 로직을 처리합니다.
 */
@Service
public class ChatApplicationService {

    private final AiAdapterFactory aiAdapterFactory;

    public ChatApplicationService(AiAdapterFactory aiAdapterFactory) {
        this.aiAdapterFactory = aiAdapterFactory;
    }

    /**
     * 지정된 AI 제공자로부터 채팅 응답을 스트리밍합니다.
     *
     * @param provider 사용할 AI 서비스 제공자 (예: "openai", "gemini")
     * @param prompt   AI 모델에게 전달할 사용자 프롬프트
     * @return AI 모델로부터의 응답을 나타내는 문자열 Flux
     */
    public Flux<String> streamChatResponse(String provider, String prompt) {
        AiServicePort aiService = aiAdapterFactory.getService(provider);
        return aiService.streamChat(prompt);
    }
}
