package com.company.vzvod.service.raport;

import com.company.vzvod.service.dto.raport.ShiftResultsRaportDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@Service
public class ShiftResultsRaportSender {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ShiftResultsRaportSender(@Value("${raport.microservice.url}") String baseUrl) {
        this.restTemplate = new RestTemplate();
        this.baseUrl = baseUrl;
    }

    public byte[] sendShiftResultsPdf(ShiftResultsRaportDto raport) {
        String url = baseUrl + "/api/reports/shift-results/pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_PDF));

        HttpEntity<ShiftResultsRaportDto> request = new HttpEntity<>(raport, headers);
        try {
            ResponseEntity<byte[]> response = restTemplate.postForEntity(url, request, byte[].class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("Failed to get PDF, status = " + response.getStatusCode());
            }
            return response.getBody() == null ? new byte[0] : response.getBody();
        } catch (HttpStatusCodeException e) {
            throw e;
        }
    }
}
