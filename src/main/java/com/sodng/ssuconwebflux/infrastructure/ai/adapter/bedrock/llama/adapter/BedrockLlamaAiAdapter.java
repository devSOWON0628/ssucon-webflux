package com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.llama.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.AbstractBedrockAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.llama.dto.BedrockLlamaStreamResponse;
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
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service("bedrock-llama")
public class BedrockLlamaAiAdapter extends AbstractBedrockAiAdapter {

    private final String llamaModelId;

    public BedrockLlamaAiAdapter(@Value("${aws.access-key}") String accessKey,
                                 @Value("${aws.secret-key}") String secretKey,
                                 @Value("${ai.bedrock.llama.model-id}") String llamaModelId) {
        super(accessKey, secretKey);
        this.llamaModelId = llamaModelId;
    }

    @Override
    public Flux<String> streamChat(String prompt) {
        String nativeRequest = createJsonRequest(prompt);
        SdkBytes body = SdkBytes.fromUtf8String(nativeRequest);

        InvokeModelWithResponseStreamRequest request = InvokeModelWithResponseStreamRequest.builder()
                .modelId(llamaModelId)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .accept(MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build();

        // Flux.create(): AWS SDK의 콜백 기반 비동기 API를 Flux 스트림으로 변환(Bridge)합니다
        return Flux.<PayloadPart>create(sink -> {
                    // AWS SDK의 비동기 응답을 처리할 핸들러를 정의합니다.
                    InvokeModelWithResponseStreamResponseHandler handler = InvokeModelWithResponseStreamResponseHandler.builder()
                            .onEventStream(publisher -> publisher.subscribe(event -> {
                                if (event instanceof PayloadPart) {
                                    sink.next((PayloadPart) event);
                                }
                            }))
                            .onComplete(sink::complete)
                            .onError(sink::error)
                            .build();

                    // AWS SDK의 비동기 스트리밍 호출을 시작합니다.
                    CompletableFuture<Void> future = bedrockClient.invokeModelWithResponseStream(request, handler);

                    // onDispose: Flux 구독이 취소될 경우, AWS SDK의 비동기 작업도 함께 취소하여 리소스를 정리합니다.
                    sink.onDispose(() -> future.cancel(true));
                })
                // --- 여기서부터는 방출된 데이터를 가공하는 후처리 파이프라인입니다. ---
                // map: 데이터 조각(PayloadPart)의 바이트를 UTF-8 문자열로 변환합니다.
                .map(payload -> payload.bytes().asString(StandardCharsets.UTF_8))
                // concatMap: 변환된 JSON 문자열을 파싱하여 실제 생성된 텍스트('generation')를 추출합니다.
                .concatMap(this::parseAndExtractTextDelta);
    }

    private String createJsonRequest(String prompt) {
        var nativeRequestTemplate = "{ \"prompt\": \"{{instruction}}\" }";
        var instruction = (
                "<|begin_of_text|><|start_header_id|>user<|end_header_id|>\\n" +
                        "{{prompt}} <|eot_id|>\\n" +
                        "<|start_header_id|>assistant<|end_header_id|>\\n"
        ).replace("{{prompt}}", prompt);
        return nativeRequestTemplate.replace("{{instruction}}", instruction);
    }

    private Mono<String> parseAndExtractTextDelta(String jsonChunk) {
        try {
            BedrockLlamaStreamResponse res = objectMapper.readValue(jsonChunk, BedrockLlamaStreamResponse.class);
            if(res.generation() != null) {
                return Mono.just(res.generation());
            }
            return Mono.empty();
        } catch (JsonProcessingException e) {
            System.out.println("Error parsing JSON chunk: " + jsonChunk);
        }
        return Mono.empty();
    }

    @Override
    public String getName() {
        return "bedrock-llama";
    }
}
