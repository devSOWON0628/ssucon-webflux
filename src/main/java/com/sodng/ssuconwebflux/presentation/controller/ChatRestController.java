package com.sodng.ssuconwebflux.presentation.controller;

import com.sodng.ssuconwebflux.application.service.ChatApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * AI 채팅 스트리밍을 위한 REST 컨트롤러.
 * 클라이언트로부터 프롬프트와 AI 제공자(OpenAI 또는 Gemini)를 받아
 * 해당 AI 서비스로부터 스트리밍 응답을 Server-Sent Events (SSE) 형태로 반환합니다.
 * WebFlux의 비동기 및 논블로킹 특성을 활용하여 실시간 채팅 경험을 제공합니다.
 */
@Tag(name = "AI Chat Stream", description = "OpenAI 및 Gemini를 이용한 실시간 채팅 스트리밍 API")
@RestController
@RequestMapping("/api/chat")
public class ChatRestController {

    private final ChatApplicationService chatApplicationService;

    public ChatRestController(ChatApplicationService chatApplicationService) {
        this.chatApplicationService = chatApplicationService;
    }

    /**
     * AI 모델로부터 채팅 응답을 Server-Sent Events (SSE) 형태로 스트리밍합니다.
     * 클라이언트는 이 엔드포인트에 연결하여 AI의 응답을 실시간으로 받을 수 있습니다.
     *
     * @param provider 사용할 AI 서비스 제공자 (예: "openai", "gemini")
     * @param prompt   AI 모델에게 전달할 사용자 프롬프트
     * @return AI 모델로부터의 응답을 포함하는 ServerSentEvent<String> Flux
     */
    @Operation(summary = "AI 채팅 스트리밍", description = "지정된 AI 서비스(OpenAI 또는 Gemini)로부터 채팅 응답을 SSE 형태로 스트리밍합니다.")
    @ApiResponse(responseCode = "200", description = "성공적인 스트리밍 응답",
            content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
                    schema = @Schema(implementation = String.class)))
    @ApiResponse(responseCode = "400", description = "잘못된 요청 (예: 지원하지 않는 AI 제공자)")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> streamChat(
            @Parameter(description = "사용할 AI 서비스 제공자 (예: openai, gemini)", required = true)
            @RequestParam String provider,
            @Parameter(description = "AI 모델에게 전달할 사용자 프롬프트", required = true)
            @RequestParam String prompt) {

        // ChatApplicationService를 통해 채팅 스트리밍 요청을 처리합니다.
        return chatApplicationService.streamChatResponse(provider, prompt)
                .map(content -> ServerSentEvent.<String>builder()
                        .data(content)
                        .build()); // 각 응답 조각을 SSE 이벤트로 변환
    }
}