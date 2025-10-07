package com.sodng.ssuconwebflux.infrastructure.adapter.ai;

import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AiServicePort 구현체들을 관리하고 요청에 따라 적절한 서비스를 제공하는 팩토리 클래스.
 * 전략 패턴의 컨텍스트 역할을 하며, 클라이언트가 특정 AI 서비스 구현체를 직접 참조하지 않도록 합니다.
 */
@Component
public class AiAdapterFactory {

    private final Map<String, AiServicePort> aiServices;

    public AiAdapterFactory(List<AiServicePort> aiServices) {
        this.aiServices = aiServices.stream()
                .collect(Collectors.toMap(AiServicePort::getName, Function.identity()));
    }

    /**
     * 주어진 서비스 이름에 해당하는 AiServicePort 구현체를 반환합니다.
     * 유효하지 않은 서비스 이름이 주어지면 IllegalArgumentException을 발생시킵니다.
     *
     * @param serviceName 요청된 AI 서비스의 이름 (예: "openai", "gemini")
     * @return 요청된 AiServicePort 구현체
     * @throws IllegalArgumentException 유효하지 않은 서비스 이름일 경우
     */
    public AiServicePort getService(String serviceName) {
        AiServicePort service = aiServices.get(serviceName.toLowerCase());
        if (service == null) {
            throw new IllegalArgumentException("Unsupported AI service: " + serviceName);
        }
        return service;
    }
}