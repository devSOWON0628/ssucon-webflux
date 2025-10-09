package com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.claude.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.AbstractBedrockAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.claude.dto.BedrockClaudeStreamResponse;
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
        // Flux.defer()를 사용하여 구독 시점에 작업을 시작하도록 합니다.
        // 이는 리액티브 스트림의 지연 실행(lazy execution) 원칙을 따릅니다.
        return Flux.defer(() -> {
            try {
                // 1. 요청 본문을 Map과 ObjectMapper를 사용하여 안전하게 생성합니다.
                String nativeRequest = createJsonRequest(prompt);

                InvokeModelWithResponseStreamRequest request = InvokeModelWithResponseStreamRequest.builder()
                        .modelId(claudeModelId)
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .accept(MediaType.APPLICATION_JSON_VALUE)
                        .body(SdkBytes.fromUtf8String(nativeRequest))
                        .build();

                // 2. Flux.create를 사용하여 AWS SDK의 콜백 기반 비동기 API를 리액티브 스트림으로 변환합니다.
                //    invokeModelWithResponseStream 메서드는 CompletableFuture<Void>를 반환하므로,
                StringBuffer stringBuffer = new StringBuffer();
                return Flux.<PayloadPart>create(sink -> {
                            // 3. Response Handler를 정의합니다.
                            InvokeModelWithResponseStreamResponseHandler handler = InvokeModelWithResponseStreamResponseHandler.builder()
                                    // onEventStream 콜백에서 실제 이벤트 스트림(Publisher)을 받습니다.
                                    .onEventStream(publisher -> publisher.subscribe(event -> {
                                        // 4. 스트림에서 받은 이벤트가 PayloadPart 타입인지 확인합니다.
                                        //    스트림은 여러 타입의 이벤트를 포함할 수 있으므로, 데이터가 포함된 PayloadPart만 필터링해야 합니다.
                                        if (event instanceof PayloadPart) {
                                            // 5. 타입이 일치하면 sink.next()로 Flux에 방출합니다.
                                            sink.next((PayloadPart) event);
                                        }
                                    }))
                                    // 6. 스트림이 완료되거나 에러가 발생하면 Flux도 동일하게 종료시킵니다.
                                    .onComplete(() -> {
                                        System.out.println(stringBuffer);
                                        sink.complete();
                                    })
                                    .onError(sink::error)
                                    .build();

                            // 7. 비동기 작업을 시작합니다.
                            //    실제 데이터는 위에서 정의한 handler를 통해 비동기적으로 전달됩니다.
                            CompletableFuture<Void> future = bedrockClient.invokeModelWithResponseStream(request, handler);

                            // 8. Flux 구독이 취소되면, 백그라운드 AWS SDK 작업도 취소하도록 설정합니다.
                            sink.onDispose(() -> future.cancel(true));
                        })
                        // 9. 방출된 PayloadPart를 후처리하는 파이프라인을 연결합니다.
                        .map(payload -> payload.bytes().asString(StandardCharsets.UTF_8)) // 바이트를 UTF-8 문자열로 변환
                        .concatMap(it ->
                                this.parseAndExtractTextDelta(it)
                                        .doOnNext(stringBuffer::append)
                        );

            } catch (JsonProcessingException e) {
                // 요청 JSON 생성 실패 시 에러를 Flux에 전파합니다.
                return Flux.error(new RuntimeException("Error creating JSON request payload.", e));
            }
        });
    }

    @Override
    public String getName() {
        return "bedrock-claude";
    }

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
            if(res.delta() != null) {
                return Mono.just(res.delta().text());
            }
            return Mono.empty();
        } catch (JsonProcessingException e) {
            System.out.println("Error parsing JSON chunk: " + jsonChunk);
        }
        return Mono.empty();
    }
}
