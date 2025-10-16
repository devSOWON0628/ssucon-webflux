package com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sodng.ssuconwebflux.chat.application.port.out.AiServicePort;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import lombok.Getter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamResponseHandler;
import software.amazon.awssdk.services.bedrockruntime.model.PayloadPart;

@Getter
public abstract class AbstractBedrockAiAdapter implements AiServicePort {

    protected final BedrockRuntimeAsyncClient bedrockClient;
    protected final ObjectMapper objectMapper;

    /**
     * sdk 사용시 응답 로직이 거의 비슷하기 때문에 abstract에서 streamChat 구현
     */
    @Override
    public Flux<String> streamChat(String prompt) {
        return Flux.defer(() -> {
            try {
                InvokeModelWithResponseStreamRequest request = createRequest(prompt);
                return createFlux(request)
                    .map(payload -> payload.bytes().asString(StandardCharsets.UTF_8))
                    .concatMap(this::parseAndExtractText); //변환된 JSON 문자열을 파싱하여 실제 생성된 텍스트를 추출
            } catch (JsonProcessingException e) {
                return Flux.error(new RuntimeException("Error creating JSON request payload.", e));
            }
        });
    }

    public AbstractBedrockAiAdapter(String accessKey, String secretKey) {
        AwsCredentialsProvider awsCredentials = StaticCredentialsProvider.create(
            AwsBasicCredentials.create(accessKey, secretKey)
        );
        this.bedrockClient = BedrockRuntimeAsyncClient.builder()
            .credentialsProvider(awsCredentials)
            .region(Region.US_EAST_1)
            .build();

        this.objectMapper = new ObjectMapper();
    }

    /**
     * llm에 요청하는 sdk request 객체를 생성하는 메서드
     * @param prompt
     * @return
     * @throws JsonProcessingException
     */
    protected abstract InvokeModelWithResponseStreamRequest createRequest(String prompt) throws JsonProcessingException;

    // llm응답에서 텍스트 추출 메서드
    protected abstract Mono<String> parseAndExtractText(String jsonChunk);

    // llm에 요청하는 json request body 생성 메서드
    protected abstract String createJsonRequest(String prompt);

    /**
     * AWS Bedrock 스트리밍 응답을 Reactor Flux로 변환하는 메서드
     * @param request Bedrock 모델 호출을 위한 스트리밍 요청 객체
     * @return PayloadPart 스트림을 포함하는 Flux
     */
    private Flux<PayloadPart> createFlux(InvokeModelWithResponseStreamRequest request) {
        return Flux.create(emitter -> {
            // AWS SDK의 스트리밍 응답을 처리할 핸들러 구성
            InvokeModelWithResponseStreamResponseHandler handler = InvokeModelWithResponseStreamResponseHandler.builder()
                // 이벤트 스트림 수신 시 호출되는 콜백
                .onEventStream(publisher -> publisher.subscribe(event -> {
                    // PayloadPart 타입의 이벤트만 필터링하여 스트림으로 전달
                    if (event instanceof PayloadPart) {
                        emitter.next((PayloadPart) event);
                    }
                }))

                .onComplete(emitter::complete) // 스트림 완료 시 호출되는 콜백
                .onError(emitter::error) // 에러 발생 시 호출되는 콜백
                .build();

            // Bedrock 클라이언트를 사용하여 비동기 스트리밍 요청 실행
            CompletableFuture<Void> future = bedrockClient.invokeModelWithResponseStream(request, handler);

            // Flux 구독 취소 시 Bedrock 요청도 함께 취소
            emitter.onDispose(() -> future.cancel(true));
        });
    }

}