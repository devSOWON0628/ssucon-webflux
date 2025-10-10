package com.sodng.ssuconwebflux.infrastructure.ai.adapter;

import com.sodng.ssuconwebflux.chat.application.port.out.AiServicePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AiAdapterFactory {

    private final Map<String, AiServicePort> aiServices;

    public AiAdapterFactory(List<AiServicePort> aiServices) {
        this.aiServices = aiServices.stream()
                .collect(Collectors.toMap(AiServicePort::getName, Function.identity()));
    }

    public AiServicePort getService(String serviceName) {
        AiServicePort service = aiServices.get(serviceName.toLowerCase());
        if (service == null) {
            throw new IllegalArgumentException("Unsupported AI service: " + serviceName);
        }
        return service;
    }
}