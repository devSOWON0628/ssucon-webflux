package com.sodng.ssuconwebflux.infrastructure.adapter.ai.bedrock.claude.dto;

public record BedrockClaudeStreamResponse(
        String type,
        Integer index,
        Delta delta,
        ContentBlock content_block
) {
    public record Delta(
            String type,
            String text
    ) {}

    public record ContentBlock(
            String type,
            String text
    ){}
}