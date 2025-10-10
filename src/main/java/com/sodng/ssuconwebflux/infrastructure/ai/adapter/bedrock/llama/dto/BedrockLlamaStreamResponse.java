package com.sodng.ssuconwebflux.infrastructure.ai.adapter.bedrock.llama.dto;

public record BedrockLlamaStreamResponse(
        String generation,
        Integer prompt_token_count,
        Integer generation_token_count,
        String stop_reason
) {
}