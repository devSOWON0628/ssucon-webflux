package com.sodng.ssuconwebflux.infrastructure.adapter.ai.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import lombok.Getter;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Getter
public abstract class AbstractAiAdapter implements AiServicePort {

    protected final WebClient webClient;
    protected final ObjectMapper objectMapper;


    public AbstractAiAdapter() {
        this.objectMapper = new ObjectMapper();
        this.webClient = WebClient.builder().build();
    }
    public AbstractAiAdapter(WebClient.Builder webClientBuilder, String baseUrl) {
        this.objectMapper = new ObjectMapper();
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
    }

    public AbstractAiAdapter(WebClient.Builder webClientBuilder, String baseUrl, String apiKey) {
        this.objectMapper = new ObjectMapper();
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    @Override
    public abstract Flux<String> streamChat(String prompt);

    @Override
    public abstract String getName();
}