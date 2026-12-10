package com.bgl.medilabosolutions.backnoteprocess.services;

import com.bgl.medilabosolutions.backnoteprocess.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.CaseServiceException;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.CaseServiceUnavailableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;


@Component
public class CaseClientRequestImpl implements CaseClientRequest {

    private final RestClient restClient;

    public CaseClientRequestImpl(RestClient caseRestClient) {
        this.restClient = caseRestClient;
    }

    @Override
    public Optional<CaseRequestDto> getCaseById(Long id) {
        try {
            CaseRequestDto patient = restClient.get()
                    .uri("/api/process/{id}", id)
                    .retrieve()
                    .body(CaseRequestDto.class);
            if (patient == null) {
                throw new CaseServiceException("Réponse vide du service des dossiers.");
            }
            return Optional.of(patient);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            throw new CaseServiceUnavailableException("Service des dossiers inaccessible.", e);
        } catch (RestClientException e) {
            throw new CaseServiceException("Erreur lors de l'appel au service des dossiers.", e);
        }
    }

}
