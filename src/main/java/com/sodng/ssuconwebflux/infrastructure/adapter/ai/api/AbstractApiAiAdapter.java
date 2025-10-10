package com.sodng.ssuconwebflux.infrastructure.adapter.ai.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sodng.ssuconwebflux.application.port.out.AiServicePort;
import lombok.Getter;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Getter
public abstract class AbstractApiAiAdapter implements AiServicePort {

    protected final WebClient webClient;
    protected final ObjectMapper objectMapper;


    public AbstractApiAiAdapter() {
        this.objectMapper = new ObjectMapper();
        this.webClient = WebClient.builder().build();
    }
    public AbstractApiAiAdapter(WebClient.Builder webClientBuilder, String baseUrl) {
        this.objectMapper = new ObjectMapper();
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
    }

    public AbstractApiAiAdapter(WebClient.Builder webClientBuilder, String baseUrl, String apiKey) {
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