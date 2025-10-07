package com.sodng.ssuconwebflux.application.service;

import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.AiAdapterFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class ChatApplicationService {

    private final AiAdapterFactory aiAdapterFactory;

    public Flux<String> streamChatResponse(String provider, String prompt) {
        AiServicePort aiService = aiAdapterFactory.getService(provider);
        return aiService.streamChat(prompt);
    }
}
