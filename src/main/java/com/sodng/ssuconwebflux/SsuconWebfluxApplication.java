package com.sodng.ssuconwebflux;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(
        info = @Info(title = "AI Chat Stream API",
                version = "1.0",
                description = "OpenAI 및 Gemini 연동을 통한 실시간 AI 채팅 스트리밍 API"))
@SpringBootApplication
public class SsuconWebfluxApplication {

    public static void main(String[] args) {
        SpringApplication.run(SsuconWebfluxApplication.class, args);
    }

}
