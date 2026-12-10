package com.bgl.medilabosolutions.backnoteprocess.services;

import com.bgl.medilabosolutions.backnoteprocess.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.CaseServiceException;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.CaseServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CaseClientRequestImplTest {

    private static final String CASE_SERVICE_URL = "http://case-service";

    @Test
    void returnsCaseWhenRemoteServiceRespondsSuccessfully() {
        RestClient.Builder builder = RestClient.builder().baseUrl(CASE_SERVICE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CaseClientRequestImpl caseClient = new CaseClientRequestImpl(builder.build());

        server.expect(requestTo(CASE_SERVICE_URL + "/api/process/42"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"sexe\":\"M\",\"dateNaissance\":\"1990-04-12\"}",
                        MediaType.APPLICATION_JSON
                ));

        assertEquals(
                Optional.of(new CaseRequestDto("M", LocalDate.of(1990, 4, 12))),
                caseClient.getCaseById(42L)
        );
        server.verify();
    }

    @Test
    void returnsEmptyWhenRemoteServiceRespondsNotFound() {
        RestClient.Builder builder = RestClient.builder().baseUrl(CASE_SERVICE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CaseClientRequestImpl caseClient = new CaseClientRequestImpl(builder.build());
        server.expect(requestTo(CASE_SERVICE_URL + "/api/process/42"))
                .andRespond(withResourceNotFound());

        assertEquals(Optional.empty(), caseClient.getCaseById(42L));
        server.verify();
    }

    @Test
    void reportsEmptySuccessfulResponseAsBadGatewayError() {
        RestClient.Builder builder = RestClient.builder().baseUrl(CASE_SERVICE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CaseClientRequestImpl caseClient = new CaseClientRequestImpl(builder.build());
        server.expect(requestTo(CASE_SERVICE_URL + "/api/process/42"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(CaseServiceException.class, () -> caseClient.getCaseById(42L));
        server.verify();
    }

    @Test
    void propagatesRemoteServerErrors() {
        RestClient.Builder builder = RestClient.builder().baseUrl(CASE_SERVICE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CaseClientRequestImpl caseClient = new CaseClientRequestImpl(builder.build());
        server.expect(requestTo(CASE_SERVICE_URL + "/api/process/42"))
                .andRespond(withServerError());

        CaseServiceException exception = assertThrows(
                CaseServiceException.class,
                () -> caseClient.getCaseById(42L)
        );
        assertInstanceOf(RestClientResponseException.class, exception.getCause());
        server.verify();
    }

    @Test
    void reportsConnectionFailuresAsServiceUnavailable() {
        RestClient.Builder builder = RestClient.builder().baseUrl(CASE_SERVICE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CaseClientRequestImpl caseClient = new CaseClientRequestImpl(builder.build());
        server.expect(requestTo(CASE_SERVICE_URL + "/api/process/42"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                        .withException(new IOException("connection failed")));

        assertThrows(CaseServiceUnavailableException.class, () -> caseClient.getCaseById(42L));
        server.verify();
    }
}
