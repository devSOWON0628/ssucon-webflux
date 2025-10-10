package com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sodng.ssuconwebflux.chat.application.port.out.AiServicePort;
import lombok.Getter;
import reactor.core.publisher.Flux;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;

@Getter
public abstract class AbstractBedrockAiAdapter implements AiServicePort {

    protected final BedrockRuntimeAsyncClient bedrockClient;
    protected final ObjectMapper objectMapper;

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

    @Override
    public abstract Flux<String> streamChat(String prompt);

    @Override
    public abstract String getName();
}