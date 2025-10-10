package com.sodng.ssuconwebflux.infrastructure.ai.adapter.api.openai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenAiStreamResponse(
        String id,
        String object,
        Long created,
        String model,
        @JsonProperty("system_fingerprint") String systemFingerprint,
        List<Choice> choices
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(
            Integer index,
            Delta delta,
            Object logprobs, // Can be null
            @JsonProperty("finish_reason") String finishReason // Can be null
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Delta(
            String content
    ) {}
}
