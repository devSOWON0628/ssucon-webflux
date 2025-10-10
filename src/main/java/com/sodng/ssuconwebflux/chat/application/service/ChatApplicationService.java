package com.sodng.ssuconwebflux.chat.application.service;

import com.sodng.ssuconwebflux.chat.application.port.in.ChatUseCase;
import com.sodng.ssuconwebflux.chat.application.port.out.AiServicePort;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.AiAdapterFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class ChatApplicationService implements ChatUseCase {

    private final AiAdapterFactory aiAdapterFactory;

    @Override
    public Flux<String> streamChatResponse(String provider, String prompt) {
        AiServicePort aiService = aiAdapterFactory.getService(provider);
        return aiService.streamChat(prompt);
    }
}
