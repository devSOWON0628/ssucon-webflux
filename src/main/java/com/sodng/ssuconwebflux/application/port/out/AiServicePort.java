package com.sodng.ssuconwebflux.application.port.out;

import reactor.core.publisher.Flux;

public interface AiServicePort {

    Flux<String> streamChat(String prompt);

    String getName();
}