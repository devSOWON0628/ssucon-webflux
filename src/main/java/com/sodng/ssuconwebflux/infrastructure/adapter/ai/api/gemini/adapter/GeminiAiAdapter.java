package com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.gemini.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.AbstractAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.gemini.dto.GeminiStreamResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * Google Gemini API와 연동하는 서비스 구현체.
 * AbstractAiAdapter를 상속하여 WebClient 및 ObjectMapper 초기화 로직을 재사용합니다.
 * Gemini의 채팅 스트리밍 기능을 제공하며, WebClient를 사용하여 비동기적이고 논블로킹 방식으로 통신합니다.
 */
@Slf4j // Lombok을 사용하여 로거를 자동으로 생성합니다.
@Service("gemini")
public class GeminiAiAdapter extends AbstractAiAdapter {

    private final String geminiApiKey;
    private final String geminiModelName;

    public GeminiAiAdapter(WebClient.Builder webClientBuilder,
                         @Value("${ai.gemini.base-url}") String geminiApiBaseUrl,
                         @Value("${ai.gemini.api-key}") String geminiApiKey,
                         @Value("${ai.gemini.model-name}") String geminiModelName) {
        super(webClientBuilder, geminiApiBaseUrl);
        this.geminiApiKey = geminiApiKey;
        this.geminiModelName = geminiModelName;
    }

    /**
     * Google Gemini 모델을 사용하여 채팅 스트리밍을 시작합니다.
     * 요청 본문은 Gemini API 형식에 맞춰 구성되며, 응답은 스트리밍 형식으로 파싱됩니다.
     *
     * @param prompt 사용자 입력 프롬프트
     * @return Gemini 모델로부터의 응답을 나타내는 문자열 Flux
     */
    @Override
    public Flux<String> streamChat(String prompt) {
        // Gemini API 요청 본문 구성
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        return this.webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/{modelName}:streamGenerateContent")
                        .queryParam("key", geminiApiKey)
                        .queryParam("alt", "sse")
                        .build(geminiModelName)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class) // 1. API 응답을 원본 문자열 스트림(Flux)으로 받음
                .doOnNext(rawEvent -> log.info("1. Raw Event Received: {}", rawEvent)) // 각 단계별 로그 추가
                .flatMap(this::parseAndExtractText); // 5. 파싱 및 텍스트 추출 (이제 호출됩니다)
    }

    private Flux<String> parseAndExtractText(String jsonString) {
        try {
            // 1. 전달받은 JSON 문자열 청크(chunk) 하나를 DTO 객체로 파싱합니다.
            GeminiStreamResponse response = objectMapper.readValue(jsonString, GeminiStreamResponse.class);

            // 2. DTO 객체에서부터 시작하여 Flux 스트림을 생성하고 데이터를 추출합니다.
            return Flux.fromIterable(response.candidates()) // List<Candidate> -> Flux<Candidate>
                    .flatMap(candidate -> Flux.fromIterable(candidate.content().parts())) // Flux<Candidate> -> Flux<Part>
                    .map(GeminiStreamResponse.Part::text); // Flux<Part> -> Flux<String>

        } catch (JsonProcessingException e) {
            log.error("Failed to parse Gemini stream JSON chunk: {}", jsonString, e);
            return Flux.error(new RuntimeException("Error parsing Gemini response chunk.", e));
        }
    }

    @Override
    public String getName() {
        return "gemini";
    }
}