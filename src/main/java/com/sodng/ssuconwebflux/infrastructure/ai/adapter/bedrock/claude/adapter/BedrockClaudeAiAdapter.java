package com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.claude.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.AbstractBedrockAiAdapter;
import com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.claude.dto.BedrockClaudeStreamResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelWithResponseStreamRequest;
import java.util.List;
import java.util.Map;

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
    protected InvokeModelWithResponseStreamRequest createRequest(String prompt) {
        String nativeRequest = createJsonRequest(prompt);
        return InvokeModelWithResponseStreamRequest.builder()
            .modelId(claudeModelId)
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .accept(MediaType.APPLICATION_JSON_VALUE)
            .body(SdkBytes.fromUtf8String(nativeRequest))
            .build();
    }

    @Override
    public String getName() {
        return "bedrock-claude";
    }

    /**
     * Bedrock Claude 모델의 스트리밍 API 형식에 맞는 JSON 요청 본문을 생성합니다.
     */
    @Override
    public String createJsonRequest(String prompt) {
        try {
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
        } catch (Exception e) {
            log.error("Bedrock Claude JSON request creation error: {}", e.getMessage());
        }
        return "";
    }

    @Override
    public Mono<String> parseAndExtractText(String jsonChunk) {
        try {
            BedrockClaudeStreamResponse res = objectMapper.readValue(jsonChunk, BedrockClaudeStreamResponse.class);
            if (res.delta() != null && res.delta().text() != null) {
                return Mono.just(res.delta().text());
            }
            return Mono.empty();
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse Bedrock stream JSON chunk: {}", jsonChunk);
            return Mono.empty();
        }
    }
}
