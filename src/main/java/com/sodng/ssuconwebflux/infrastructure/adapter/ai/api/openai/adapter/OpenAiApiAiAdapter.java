package com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.openai.adapter;

import com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.AbstractApiAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.openai.dto.OpenAiStreamResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * OpenAI API와 연동하는 서비스 구현체.
 * AbstractAiAdapter를 상속하여 WebClient 및 ObjectMapper 초기화 로직을 재사용합니다.
 * OpenAI의 채팅 스트리밍 기능을 제공하며, WebClient를 사용하여 비동기적이고 논블로킹 방식으로 통신합니다.
 */
@Slf4j // Lombok을 사용하여 로거를 자동으로 생성합니다.
@Service("openai")
public class OpenAiApiAiAdapter extends AbstractApiAiAdapter {

    private final String openaiApiKey;
    private final String openaiModelName;

    public OpenAiApiAiAdapter(WebClient.Builder webClientBuilder,
                         @Value("${ai.openai.base-url}") String openaiApiBaseUrl,
                         @Value("${ai.openai.api-key}") String openaiApiKey,
                         @Value("${ai.openai.model-name}") String openaiModelName) {
        super(webClientBuilder, openaiApiBaseUrl, openaiApiKey);
        this.openaiApiKey = openaiApiKey;
        this.openaiModelName = openaiModelName;
    }

    @Override
    public Flux<String> streamChat(String prompt) {
        // OpenAI API 요청 본문 구성
        Map<String, Object> requestBody = Map.of(
                "model", openaiModelName,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "stream", true
        );

        return webClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class) // 응답 본문을 String 라인 단위의 스트림(Flux)으로 변환합니다.
                .flatMap(this::parseOpenAiSseEvent) // 각 SSE 이벤트 라인을 파싱하여 실제 텍스트 데이터만 추출합니다.
                .filter(s -> !s.isEmpty()); // 파싱 과정에서 발생할 수 있는 빈 문자열을 최종 스트림에서 제거합니다.
    }

    private Flux<String> parseOpenAiSseEvent(String sseEvent) {
        try {
            OpenAiStreamResponse response = objectMapper.readValue(sseEvent, OpenAiStreamResponse.class);

            // 응답 객체의 choices 리스트를 Flux 스트림으로 만듭니다.
            return Flux.fromIterable(response.choices())
                    .flatMap(choice -> {
                        String content = choice.delta().content();
                        return content != null ? Flux.just(content) : Flux.empty();
                    });
        } catch (Exception e) {
             log.error("SSE 파싱 중 오류 발생 (또는 스트림 종료): {}", sseEvent);
        }
        return Flux.empty();
    }

    @Override
    public String getName() {
        return "openai";
    }
}