package com.bgl.back_note.services;

import com.bgl.back_note.dto.ProcessRequestDto;
import com.bgl.back_note.dto.ProcessResponseDto;
import com.bgl.back_note.enums.RiskState;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ProcessClientImplTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://process");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ProcessClientImpl client = new ProcessClientImpl(builder.build());
    private final ProcessRequestDto request = new ProcessRequestDto(
            42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE);

    @Test
    void sendPostsRequestAndReturnsResponse() {
        server.expect(once(), requestTo("http://process/api/process"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"patientId":42,"height":175,"weight":70,"isSmoker":true,"hemoglobin":6.1,
                         "cholesterol":180.0,"microalbumin":20.0,"patientNote":"Follow-up","riskState":"NONE"}
                        """))
                .andRespond(withSuccess("{\"riskState\":\"BORDERLINE\"}", MediaType.APPLICATION_JSON));

        assertEquals(new ProcessResponseDto(RiskState.BORDERLINE), client.send(request));
        server.verify();
    }

    @Test
    void sendPropagatesServerErrors() {
        server.expect(requestTo("http://process/api/process")).andRespond(withServerError());
        assertThrows(HttpServerErrorException.class, () -> client.send(request));
        server.verify();
    }
}
