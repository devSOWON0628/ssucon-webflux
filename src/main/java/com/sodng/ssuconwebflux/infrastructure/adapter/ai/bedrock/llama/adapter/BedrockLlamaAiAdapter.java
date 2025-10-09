package com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.llama.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.AbstractBedrockAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.llama.dto.BedrockLlamaStreamResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamResponseHandler;
import software.amazon.awssdk.services.bedrockruntime.model.PayloadPart;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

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
        var nativeRequestTemplate = "{ \"prompt\": \"{{instruction}}\" }";
        var instruction = (
                "<|begin_of_text|><|start_header_id|>user<|end_header_id|>\\n" +
                        "{{prompt}} <|eot_id|>\\n" +
                        "<|start_header_id|>assistant<|end_header_id|>\\n"
        ).replace("{{prompt}}", prompt);
        var nativeRequest = nativeRequestTemplate.replace("{{instruction}}", instruction);

        SdkBytes body = SdkBytes.fromUtf8String(nativeRequest);

        InvokeModelWithResponseStreamRequest request = InvokeModelWithResponseStreamRequest.builder()
                .modelId(llamaModelId)
                .contentType("application/json")
                .accept("application/json")
                .body(body)
                .build();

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
