package com.sodng.ssuconwebflux.infrastructure.ai.adapter.api.gemini.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.api.AbstractApiAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.api.gemini.dto.GeminiStreamResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Slf4j
@Service("gemini")
public class GeminiApiAiAdapter extends AbstractApiAiAdapter {

    private final String geminiApiKey;
    private final String geminiModelName;

    public GeminiApiAiAdapter(WebClient.Builder webClientBuilder,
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
                        .queryParam("alt", "sse") // Server-Sent Events 형식으로 응답 요청
                        .build(geminiModelName)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                // API 응답 본문을 String 타입의 Flux로 변환합니다.
                // SSE 스트림에서는 각 이벤트가 별도의 String 객체로 스트림에 발행(emit)됩니다.
                .bodyToFlux(String.class)
                // (디버깅용) 스트림을 통해 데이터가 들어올 때마다 로그를 남깁니다.
                .doOnNext(rawEvent -> log.info("Raw Event Received: {}", rawEvent))
                // flatMap을 사용하여 각 JSON 문자열 이벤트를 파싱하고, 그 결과로 생성된 새로운 Flux<String>을
                .flatMap(this::parseAndExtractText);
    }

    /**
     * Gemini API로부터 받은 SSE 이벤트(JSON 문자열) 하나를 파싱하여
     * 실제 텍스트 내용만 추출하는 Flux 스트림으로 변환합니다.
     *
     * @param jsonString SSE 이벤트로 받은 단일 JSON 데이터 청크
     * @return 추출된 텍스트를 포함하는 Flux<String>
     */
    private Flux<String> parseAndExtractText(String jsonString) {
        try {
            GeminiStreamResponse response = objectMapper.readValue(jsonString, GeminiStreamResponse.class);

            return Flux.fromIterable(response.candidates())
                    .flatMap(candidate -> Flux.fromIterable(candidate.content().parts()))
                    .map(GeminiStreamResponse.Part::text);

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