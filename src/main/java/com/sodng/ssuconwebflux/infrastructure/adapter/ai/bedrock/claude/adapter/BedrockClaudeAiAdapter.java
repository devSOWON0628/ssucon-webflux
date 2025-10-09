package com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.claude.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.AbstractBedrockAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.claude.dto.BedrockClaudeStreamResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamResponseHandler;
import software.amazon.awssdk.services.bedrockruntime.model.PayloadPart;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service("bedrock-claude")
public class BedrockClaudeAiAdapter extends AbstractBedrockAiAdapter {
    private final String claudeModelId;

    public BedrockClaudeAiAdapter(
            @Value("${aws.access-key}") String accessKey,
            @Value("${aws.secret-key}") String secretKey,
            @Value("${ai.bedrock.claude.model-id}") String claudeModelId
    ) {
        super(accessKey, secretKey);
        this.claudeModelId = claudeModelId;
    }

    @Override
    public Flux<String> streamChat(String prompt) {
        return Flux.defer(() -> {
            try {
                String nativeRequest = createJsonRequest(prompt);

                InvokeModelWithResponseStreamRequest request = InvokeModelWithResponseStreamRequest.builder()
                        .modelId(claudeModelId)
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .accept(MediaType.APPLICATION_JSON_VALUE)
                        .body(SdkBytes.fromUtf8String(nativeRequest))
                        .build();

                // Flux.create(): AWS SDK의 콜백 기반 비동기 API를 Flux 스트림으로 변환(Bridge)합니다.
                return Flux.<PayloadPart>create(sink -> {
                            // AWS SDK의 비동기 응답을 처리할 핸들러를 정의합니다.
                            InvokeModelWithResponseStreamResponseHandler handler = InvokeModelWithResponseStreamResponseHandler.builder()
                                    // onEventStream: AWS로부터 이벤트 스트림(Publisher)을 받으면 호출됩니다.
                                    .onEventStream(publisher -> publisher.subscribe(event -> {
                                        // 스트림 이벤트 중 실제 데이터 조각을 담고 있는 PayloadPart 타입만 필터링합니다.
                                        if (event instanceof PayloadPart) {
                                            // 필터링된 데이터 조각을 Flux 스트림으로 방출(emit)합니다.
                                            sink.next((PayloadPart) event);
                                        }
                                    }))
                                    .onComplete(sink::complete)
                                    .onError(sink::error)
                                    .build();

                            // AWS SDK의 비동기 스트리밍 호출을 시작합니다. 결과는 위에서 정의한 핸들러를 통해 비동기적으로 전달됩니다.
                            CompletableFuture<Void> future = bedrockClient.invokeModelWithResponseStream(request, handler);

                            // onDispose: Flux 구독이 취소될 경우, AWS SDK의 비동기 작업도 함께 취소하여 리소스를 정리합니다.
                            sink.onDispose(() -> future.cancel(true));
                        })
                        // --- 여기서부터는 방출된 데이터를 가공하는 후처리 파이프라인입니다. ---
                        // map: 데이터 조각(PayloadPart)의 바이트를 UTF-8 문자열로 변환합니다.
                        .map(payload -> payload.bytes().asString(StandardCharsets.UTF_8))
                        // concatMap: 변환된 JSON 문자열을 파싱하여 실제 텍스트('delta')를 추출합니다. concatMap을 사용하여 순서를 보장합니다.
                        .concatMap(this::parseAndExtractTextDelta);

            } catch (JsonProcessingException e) {
                return Flux.error(new RuntimeException("Error creating JSON request payload.", e));
            }
        });
    }

    @Override
    public String getName() {
        return "bedrock-claude";
    }

    /**
     * Bedrock Claude 모델의 스트리밍 API 형식에 맞는 JSON 요청 본문을 생성합니다.
     */
    private String createJsonRequest(String prompt) throws JsonProcessingException {
        Map<String, Object> message = Map.of(
                "role", "user",
                "content", prompt
        );

        Map<String, Object> requestBody = Map.of(
                "anthropic_version", "bedrock-2023-05-31",
                "max_tokens", 1024,
                "temperature", 0.5,
                "messages", List.of(message)
        );

        return objectMapper.writeValueAsString(requestBody);
    }

    private Mono<String> parseAndExtractTextDelta(String jsonChunk) {
        try {
            BedrockClaudeStreamResponse res = objectMapper.readValue(jsonChunk, BedrockClaudeStreamResponse.class);
            if (res.delta() != null && res.delta().text() != null) {
                return Mono.just(res.delta().text());
            }
            return Mono.empty();
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse Bedrock stream JSON chunk: {}", jsonChunk, e);
            return Mono.empty();
        }
    }
}
