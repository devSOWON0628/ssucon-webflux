package com.sodng.ssuconwebflux.chat.application.port.out;

import reactor.core.publisher.Flux;

public interface AiServicePort {

    Flux<String> streamChat(String prompt);

    String getName(); // llm 이름 가져오는거
}