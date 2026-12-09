package com.bgl.back_note.services;


import com.bgl.back_note.dto.ProcessRequestDto;
import com.bgl.back_note.dto.ProcessResponseDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProcessClientImpl implements ProcessClient {

    private final RestClient restClient;

    public ProcessClientImpl(RestClient processRestClient) {
        this.restClient = processRestClient;
    }

    @Override
    public ProcessResponseDto send(ProcessRequestDto body) {
        return restClient.post()
                .uri("/api/process")
                .body(body)
                .retrieve()
                .body(ProcessResponseDto.class);
    }
}