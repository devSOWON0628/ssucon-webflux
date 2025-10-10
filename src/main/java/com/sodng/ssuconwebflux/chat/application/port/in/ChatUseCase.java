package com.sodng.ssuconwebflux.chat.application.port.in;

import reactor.core.publisher.Flux;

public interface ChatUseCase {
    Flux<String> streamChatResponse(String provider, String prompt);
}
