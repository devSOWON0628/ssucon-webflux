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
    protected InvokeModelWithResponseStreamRequest createRequest(String prompt) throws JsonProcessingException {
        String nativeRequest = createJsonRequest(prompt);
        return InvokeModelWithResponseStreamRequest.builder()
            .modelId(llamaModelId)
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .accept(MediaType.APPLICATION_JSON_VALUE)
            .body(SdkBytes.fromUtf8String(nativeRequest))
            .build();
    }

    @Override
    public String createJsonRequest(String prompt) {
        var nativeRequestTemplate = "{ \"prompt\": \"{{instruction}}\" }";
        var instruction = (
                "<|begin_of_text|><|start_header_id|>user<|end_header_id|>\\n" +
                        "{{prompt}} <|eot_id|>\\n" +
                        "<|start_header_id|>assistant<|end_header_id|>\\n"
        ).replace("{{prompt}}", prompt);
        return nativeRequestTemplate.replace("{{instruction}}", instruction);
    }


    @Override
    public Mono<String> parseAndExtractText(String jsonChunk) {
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
