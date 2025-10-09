package com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.openai.adapter;

import com.sodng.ssuconwebflux.infrastructure.adapter.ai.api.AbstractAiAdapter;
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
public class OpenAiAiAdapter extends AbstractAiAdapter {

    private final String openaiApiKey;
    private final String openaiModelName;

    public OpenAiAiAdapter(WebClient.Builder webClientBuilder,
                         @Value("${ai.openai.base-url}") String openaiApiBaseUrl,
                         @Value("${ai.openai.api-key}") String openaiApiKey,
                         @Value("${ai.openai.model-name}") String openaiModelName) {
        super(webClientBuilder, openaiApiBaseUrl, openaiApiKey);
        this.openaiApiKey = openaiApiKey;
        this.openaiModelName = openaiModelName;
    }

    /**
     * OpenAI의 gpt-3.5-turbo 모델을 사용하여 채팅 스트리밍을 시작합니다.
     * 요청 본문은 OpenAI API 형식에 맞춰 구성되며, 응답은 Server-Sent Events (SSE) 형식으로 파싱됩니다.
     *
     * @param prompt 사용자 입력 프롬프트
     * @return OpenAI 모델로부터의 응답을 나타내는 문자열 Flux
     */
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
                .bodyToFlux(String.class) // 응답을 String Flux로 받음
                .flatMap(this::parseOpenAiSseEvent) // SSE 이벤트를 파싱하여 실제 메시지 추출
                .filter(s -> !s.isEmpty()); // 빈 문자열 필터링
    }

    /**
     * OpenAI SSE 응답 문자열을 파싱하여 실제 메시지 내용을 추출합니다.
     * 각 SSE 이벤트는 'data: {json}' 형태로 오므로, JSON을 파싱하여 'content' 필드를 찾습니다.
     * '[DONE]' 메시지나 에러 발생 시 빈 문자열을 반환합니다.
     *
     * @param sseEvent OpenAI로부터 받은 SSE 이벤트 문자열
     * @return 추출된 메시지 내용 또는 빈 문자열
     */
    private Flux<String> parseOpenAiSseEvent(String sseEvent) {
        try {
            OpenAiStreamResponse response = objectMapper.readValue(sseEvent, OpenAiStreamResponse.class);
            return Flux.fromIterable(response.choices())
                    .flatMap(choice -> {
                        String content = choice.delta().content();
                        return content != null ? Flux.just(content) : Flux.empty();
                    });
        } catch (Exception e) {
            log.error("Logging error: {}", e.getMessage());
        }


        return Flux.empty();
    }

    @Override
    public String getName() {
        return "openai";
    }
}